//! Upload engine (stage 07): bounded parallel POST streams, preallocated payload
//! buffer, same ramp/steady/confidence and cancellation discipline as download.

use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::Arc;
use std::time::{Duration, Instant};

use nn_core::{CancelFlag, CoreError, Phase};
use nn_stats::{summarize_throughput, Confidence};
use tokio::task::JoinSet;

use crate::http::{self, Endpoint};
use crate::throughput::{ProgressUpdate, UploadConfig};

const TICK_MS: u64 = 100;
const PROGRESS_MIN_MS: u64 = 70;

#[derive(Debug, Clone, PartialEq)]
pub struct UploadResult {
    pub upload_bps: u64,
    pub samples: u32,
    pub bytes_used: u64,
    pub duration_ms: u64,
    pub confidence: Confidence,
    pub connections_peak: u32,
}

fn fill_payload(buf: &mut [u8]) {
    // Deterministic incompressible-ish pattern generated once per connection.
    let mut state = 0x9E37_79B9u32;
    for byte in buf.iter_mut() {
        state = state.wrapping_mul(1_664_525).wrapping_add(1_013_904_223);
        *byte = (state >> 24) as u8;
    }
}

fn reserve_budget(reserved: &AtomicU64, cap: u64, want: u64) -> u64 {
    let mut current = reserved.load(Ordering::Relaxed);
    loop {
        if current >= cap || want == 0 {
            return 0;
        }
        let take = want.min(cap - current);
        match reserved.compare_exchange_weak(
            current,
            current + take,
            Ordering::AcqRel,
            Ordering::Relaxed,
        ) {
            Ok(_) => return take,
            Err(actual) => current = actual,
        }
    }
}

#[derive(Clone)]
struct Shared {
    endpoint: Endpoint,
    cap: u64,
    request_bytes: u64,
    deadline: Instant,
    total: Arc<AtomicU64>,
    reserved: Arc<AtomicU64>,
    cancel: Arc<CancelFlag>,
}

async fn upload_connection_loop(shared: Shared) -> Result<(), CoreError> {
    let Shared {
        endpoint,
        cap,
        request_bytes,
        deadline,
        total,
        reserved,
        cancel,
    } = shared;
    let mut payload = vec![0x5Au8; 64 * 1024];
    fill_payload(&mut payload);
    loop {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        let now = Instant::now();
        if now >= deadline || total.load(Ordering::Relaxed) >= cap {
            return Ok(());
        }
        let remaining_time = deadline.saturating_duration_since(now);
        if remaining_time < Duration::from_millis(50) {
            return Ok(());
        }
        let opened = tokio::time::timeout(
            remaining_time,
            http::post_open(&endpoint, &endpoint.upload_path, request_bytes, &cancel),
        )
        .await;
        let mut stream = match opened {
            Ok(Ok(stream)) => stream,
            Ok(Err(CoreError::Cancelled)) => return Err(CoreError::Cancelled),
            Ok(Err(err)) => return Err(err),
            Err(_) => return Ok(()),
        };
        let mut sent_for_request = 0u64;
        while sent_for_request < request_bytes {
            if cancel.is_cancelled() {
                return Err(CoreError::Cancelled);
            }
            let now = Instant::now();
            if now >= deadline {
                return Ok(());
            }
            let remaining_request = request_bytes - sent_for_request;
            let total_now = total.load(Ordering::Relaxed);
            if total_now >= cap {
                return Ok(());
            }
            let want = remaining_request.min(payload.len() as u64);
            let granted = reserve_budget(&reserved, cap, want);
            if granted == 0 {
                tokio::time::sleep(Duration::from_millis(10)).await;
                if total.load(Ordering::Relaxed) >= cap {
                    return Ok(());
                }
                continue;
            }
            let chunk = &payload[..granted as usize];
            let write_timeout = deadline
                .saturating_duration_since(Instant::now())
                .min(Duration::from_secs(5))
                .max(Duration::from_millis(20));
            let result =
                tokio::time::timeout(write_timeout, http::write_body(&mut stream, chunk)).await;
            match result {
                Ok(Ok(())) => {
                    total.fetch_add(granted, Ordering::Relaxed);
                    sent_for_request += granted;
                }
                Ok(Err(err)) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    return Err(err);
                }
                Err(_) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    if cancel.is_cancelled() {
                        return Err(CoreError::Cancelled);
                    }
                    return Err(CoreError::Timeout {
                        phase: Phase::Upload,
                    });
                }
            }
        }
        // Finish the POST and read response status. Response failures mark only upload failed.
        let finished = tokio::time::timeout(
            deadline
                .saturating_duration_since(Instant::now())
                .max(Duration::from_millis(50)),
            async {
                http::flush_stream(&mut stream).await?;
                http::finish_post(&mut stream, &cancel, Phase::Upload).await
            },
        )
        .await;
        match finished {
            Ok(Ok(())) => {}
            Ok(Err(CoreError::Cancelled)) => return Err(CoreError::Cancelled),
            Ok(Err(err)) => return Err(err),
            Err(_) => return Ok(()),
        }
        if sent_for_request < request_bytes {
            return Err(CoreError::ServerUnreachable {
                server: endpoint.server_id.clone(),
            });
        }
    }
}

fn spawn_upload(tasks: &mut JoinSet<Result<(), CoreError>>, shared: &Shared) {
    let cloned = shared.clone();
    tasks.spawn(upload_connection_loop(cloned));
}

pub async fn upload_async<F>(
    endpoint: &Endpoint,
    config: &UploadConfig,
    on_progress: &F,
    cancel: Arc<CancelFlag>,
) -> Result<UploadResult, CoreError>
where
    F: Fn(ProgressUpdate) + Send + Sync,
{
    let cap = config.mode.data_cap_bytes();
    let timeout = Duration::from_millis(config.phase_timeout_ms.clamp(5_000, 60_000));
    let start = Instant::now();
    let deadline = start + timeout;
    let total = Arc::new(AtomicU64::new(0));
    let reserved = Arc::new(AtomicU64::new(0));
    let target_connections = config.max_connections.clamp(1, 8);
    let initial_connections = target_connections.min(4);
    // Keep individual POST bodies within a conservative server-friendly size.
    let request_bytes = (cap / u64::from(initial_connections)).clamp(256_000, 10_000_000);

    let shared = Shared {
        endpoint: endpoint.clone(),
        cap,
        request_bytes,
        deadline,
        total: Arc::clone(&total),
        reserved: Arc::clone(&reserved),
        cancel: Arc::clone(&cancel),
    };
    let mut tasks: JoinSet<Result<(), CoreError>> = JoinSet::new();
    for _ in 0..initial_connections {
        spawn_upload(&mut tasks, &shared);
    }
    let mut active = initial_connections;
    let mut peak_connections = initial_connections;
    let mut adaptive_done = initial_connections >= target_connections;
    let mut samples: Vec<f64> = Vec::with_capacity(700);
    let mut byte_trace: Vec<(f64, u64)> = Vec::with_capacity(700);
    let mut last_bytes = 0u64;
    let mut last_tick = Instant::now();
    let mut last_progress = start - Duration::from_secs(1);
    let mut first_error: Option<CoreError> = None;
    let mut interval = tokio::time::interval(Duration::from_millis(TICK_MS));
    interval.set_missed_tick_behavior(tokio::time::MissedTickBehavior::Skip);

    loop {
        tokio::select! {
            _ = interval.tick() => {
                if cancel.is_cancelled() {
                    tasks.abort_all();
                    return Err(CoreError::Cancelled);
                }
                let now = Instant::now();
                let bytes_now = total.load(Ordering::Relaxed);
                let dt = now.duration_since(last_tick).as_secs_f64().max(0.001);
                let instant_bps = (bytes_now.saturating_sub(last_bytes) as f64) * 8.0 / dt;
                samples.push(instant_bps);
                byte_trace.push((now.duration_since(start).as_secs_f64(), bytes_now));
                last_bytes = bytes_now;
                last_tick = now;
                if !adaptive_done && initial_connections < target_connections
                    && now.duration_since(start) >= Duration::from_millis(1_500)
                    && bytes_now < cap
                {
                    let extra = target_connections - initial_connections;
                    for _ in 0..extra {
                        spawn_upload(&mut tasks, &shared);
                    }
                    active += extra;
                    peak_connections = peak_connections.max(initial_connections + extra);
                    adaptive_done = true;
                }
                if now.duration_since(last_progress) >= Duration::from_millis(PROGRESS_MIN_MS)
                    && now < deadline
                {
                    last_progress = now;
                    emit(on_progress, ProgressUpdate {
                        phase: Phase::Upload,
                        elapsed_ms: now.duration_since(start).as_millis() as u64,
                        instant_bps,
                        bytes_so_far: bytes_now,
                        connections_active: active,
                        data_cap_bytes: cap,
                        partial_bps: None,
                        loaded_ping_us: None,
                    });
                }
                if now >= deadline {
                    tasks.abort_all();
                    if bytes_now == 0 {
                        return Err(CoreError::Timeout { phase: Phase::Upload });
                    }
                    break;
                }
                if active == 0 || bytes_now >= cap {
                    tasks.abort_all();
                    break;
                }
            }
            joined = tasks.join_next(), if active > 0 => {
                match joined {
                    Some(Ok(Ok(()))) => { active = active.saturating_sub(1); }
                    Some(Ok(Err(err))) => {
                        active = active.saturating_sub(1);
                        if first_error.is_none() {
                            first_error = Some(err);
                        }
                    }
                    Some(Err(_)) => { active = active.saturating_sub(1); }
                    None => { active = 0; }
                }
            }
        }
    }
    let elapsed = start.elapsed();
    let bytes_used = total.load(Ordering::Relaxed);
    if bytes_used == 0 {
        return Err(first_error.unwrap_or(CoreError::ServerRefused {
            server: config.server_id.clone(),
            status: 0,
        }));
    }
    let summary =
        summarize_throughput(&samples).ok_or_else(|| CoreError::internal("upload_stats"))?;
    // Upload writes can block on the OS send buffer while the peer drains it, so per-tick
    // instantaneous deltas contain long zero runs on fast links. Measure the steady phase as
    // bytes / elapsed over the same 20% ramp window; keep the tick summary for confidence.
    let steady_bps = if byte_trace.len() >= 2 {
        let ramp = (byte_trace.len() / 5).min(byte_trace.len() - 2);
        let (t0, b0) = byte_trace[ramp];
        match byte_trace.last() {
            Some(&(t1, b1)) if t1 > t0 => (b1.saturating_sub(b0) as f64) * 8.0 / (t1 - t0),
            _ => summary.mean_bps,
        }
    } else {
        summary.mean_bps
    };
    let result = UploadResult {
        upload_bps: steady_bps.max(0.0) as u64,
        samples: summary.samples,
        bytes_used,
        duration_ms: elapsed.as_millis() as u64,
        confidence: summary.confidence,
        connections_peak: peak_connections,
    };
    emit(
        on_progress,
        ProgressUpdate {
            phase: Phase::Finishing,
            elapsed_ms: result.duration_ms,
            instant_bps: result.upload_bps as f64,
            bytes_so_far: bytes_used,
            connections_active: 0,
            data_cap_bytes: cap,
            partial_bps: None,
            loaded_ping_us: None,
        },
    );
    Ok(result)
}

fn emit<F: Fn(ProgressUpdate)>(on_progress: &F, update: ProgressUpdate) {
    let _ = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| on_progress(update)));
}
