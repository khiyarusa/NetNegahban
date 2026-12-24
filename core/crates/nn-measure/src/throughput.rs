//! Throughput engine (download in stage 06; upload/loaded latency added stage 07).
//!
//! Design: bounded parallel HTTP(S) streams, one preallocated 64 KiB buffer per
//! connection, global byte cap enforced by reading at most the remaining budget,
//! 10 Hz sampler into a preallocated Vec, ramp-up exclusion + steady median via
//! `nn-stats`, progress coalesced to ~10 Hz, cancellation checked every 100 ms.

use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::{Arc, OnceLock};
use std::time::{Duration, Instant};

use nn_core::{CancelFlag, CoreError, Phase};
use nn_stats::{summarize_throughput, Confidence};
use tokio::runtime::Runtime;
use tokio::task::JoinSet;

use crate::http::{self, Endpoint};
use crate::SpeedMode;

const TICK_MS: u64 = 100;
const PROGRESS_MIN_MS: u64 = 70;
const CONNECTIONS_DEFAULT: u32 = 4;
const CONNECTIONS_MAX: u32 = 8;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Server {
    pub id: String,
    pub name_key: String,
    pub city: String,
    pub endpoint: Endpoint,
}

/// Bundled server allowlist (no remote config; updates ship with app updates).
#[must_use]
pub fn bundled_servers() -> Vec<Server> {
    vec![Server {
        id: "cloudflare".to_owned(),
        name_key: "server.cloudflare".to_owned(),
        city: "Anycast (Global)".to_owned(),
        endpoint: Endpoint {
            server_id: "cloudflare".to_owned(),
            name_key: "server.cloudflare".to_owned(),
            city: "Anycast (Global)".to_owned(),
            host: "speed.cloudflare.com".to_owned(),
            port: 443,
            tls: true,
            download_path: "/__down?bytes={bytes}".to_owned(),
            upload_path: "/__up".to_owned(),
        },
    }]
}

pub fn resolve_server(server_id: &str) -> Result<Server, CoreError> {
    nn_core::error::validate::id("server_id", server_id)?;
    bundled_servers()
        .into_iter()
        .find(|s| s.id == server_id)
        .ok_or_else(|| CoreError::invalid("server_id", "unknown_server"))
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DownloadConfig {
    pub mode: SpeedMode,
    pub server_id: String,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
}

impl Default for DownloadConfig {
    fn default() -> Self {
        Self {
            mode: SpeedMode::Normal,
            server_id: "cloudflare".to_owned(),
            max_connections: CONNECTIONS_DEFAULT,
            phase_timeout_ms: 15_000,
        }
    }
}

impl DownloadConfig {
    pub fn validate(&self) -> Result<(), CoreError> {
        resolve_server(&self.server_id)?;
        if !(1..=CONNECTIONS_MAX).contains(&self.max_connections) {
            return Err(CoreError::invalid("max_connections", "range_1_8"));
        }
        if !(5_000..=60_000).contains(&self.phase_timeout_ms) {
            return Err(CoreError::invalid("phase_timeout_ms", "range_5000_60000"));
        }
        Ok(())
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct UploadConfig {
    pub mode: SpeedMode,
    pub server_id: String,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
}

impl UploadConfig {
    pub fn validate(&self) -> Result<(), CoreError> {
        resolve_server(&self.server_id)?;
        if !(1..=CONNECTIONS_MAX).contains(&self.max_connections) {
            return Err(CoreError::invalid("max_connections", "range_1_8"));
        }
        if !(5_000..=60_000).contains(&self.phase_timeout_ms) {
            return Err(CoreError::invalid("phase_timeout_ms", "range_5000_60000"));
        }
        Ok(())
    }
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct ProgressUpdate {
    pub phase: Phase,
    pub elapsed_ms: u64,
    pub instant_bps: f64,
    pub bytes_so_far: u64,
    pub connections_active: u32,
    pub data_cap_bytes: u64,
    pub partial_bps: Option<f64>,
    pub loaded_ping_us: Option<u64>,
}

#[derive(Debug, Clone, PartialEq)]
pub struct DownloadResult {
    pub server_id: String,
    pub server_city: String,
    pub download_bps: u64,
    pub samples: u32,
    pub bytes_used: u64,
    pub duration_ms: u64,
    pub confidence: Confidence,
    pub connections_peak: u32,
}

pub fn shared_runtime() -> Option<&'static Runtime> {
    static RUNTIME: OnceLock<Option<Runtime>> = OnceLock::new();
    RUNTIME
        .get_or_init(|| {
            let workers = std::thread::available_parallelism()
                .map(|n| n.get().clamp(2, 4))
                .unwrap_or(2);
            tokio::runtime::Builder::new_multi_thread()
                .worker_threads(workers)
                .thread_name("nn-core")
                .enable_all()
                .build()
                .ok()
        })
        .as_ref()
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

/// Blocking entry used by the FFI facade (Kotlin calls it on Dispatchers.IO).
pub fn run_download<F>(
    config: &DownloadConfig,
    on_progress: F,
    cancel: Arc<CancelFlag>,
) -> Result<DownloadResult, CoreError>
where
    F: Fn(ProgressUpdate) + Send + Sync,
{
    config.validate()?;
    let server = resolve_server(&config.server_id)?;
    let rt = shared_runtime().ok_or_else(|| CoreError::internal("runtime_init"))?;
    rt.block_on(download_async(
        &server.endpoint,
        config,
        &on_progress,
        cancel,
    ))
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

async fn connection_loop(shared: Shared) -> Result<(), CoreError> {
    let Shared {
        endpoint,
        cap,
        request_bytes,
        deadline,
        total,
        reserved,
        cancel,
    } = shared;
    let mut buf = vec![0u8; 64 * 1024];
    loop {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        let now = Instant::now();
        if now >= deadline {
            return Ok(());
        }
        if total.load(Ordering::Relaxed) >= cap {
            return Ok(());
        }
        let remaining_time = deadline.saturating_duration_since(now);
        if remaining_time < Duration::from_millis(50) {
            return Ok(());
        }
        let path = http::download_path_for(&endpoint, request_bytes);
        let opened =
            tokio::time::timeout(remaining_time, http::get(&endpoint, &path, &cancel)).await;
        let (mut stream, mut mode) = match opened {
            Ok(Ok(value)) => value,
            Ok(Err(CoreError::Cancelled)) => return Err(CoreError::Cancelled),
            Ok(Err(err)) => return Err(err),
            Err(_) => return Ok(()),
        };
        loop {
            if cancel.is_cancelled() {
                return Err(CoreError::Cancelled);
            }
            let current = total.load(Ordering::Relaxed);
            if current >= cap {
                return Ok(());
            }
            let want = (cap - current).min(buf.len() as u64).max(1);
            let granted = reserve_budget(&reserved, cap, want);
            if granted == 0 {
                tokio::time::sleep(Duration::from_millis(10)).await;
                if total.load(Ordering::Relaxed) >= cap {
                    return Ok(());
                }
                continue;
            }
            let remaining_time = deadline.saturating_duration_since(Instant::now());
            if remaining_time.is_zero() {
                reserved.fetch_sub(granted, Ordering::AcqRel);
                return Ok(());
            }
            let read = tokio::time::timeout(
                remaining_time,
                http::read_body_chunk(&mut stream, &mut buf, &mut mode, granted as usize, &cancel),
            )
            .await;
            match read {
                Ok(Ok(0)) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    break;
                }
                Ok(Ok(n)) => {
                    reserved.fetch_sub(granted - n as u64, Ordering::AcqRel);
                    total.fetch_add(n as u64, Ordering::Relaxed);
                }
                Ok(Err(CoreError::Cancelled)) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    return Err(CoreError::Cancelled);
                }
                Ok(Err(err)) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    return Err(err);
                }
                Err(_) => {
                    reserved.fetch_sub(granted, Ordering::AcqRel);
                    return Ok(());
                }
            }
        }
        // Response ended before cap/time: reconnect briefly to keep measuring.
        tokio::time::sleep(Duration::from_millis(20)).await;
    }
}

fn spawn_connection(tasks: &mut JoinSet<Result<(), CoreError>>, shared: &Shared) {
    let cloned = shared.clone();
    tasks.spawn(connection_loop(cloned));
}

/// Core async download test. Public for fixture integration tests.
pub async fn download_async<F>(
    endpoint: &Endpoint,
    config: &DownloadConfig,
    on_progress: &F,
    cancel: Arc<CancelFlag>,
) -> Result<DownloadResult, CoreError>
where
    F: Fn(ProgressUpdate) + Send + Sync,
{
    let cap = config.mode.data_cap_bytes();
    let timeout = Duration::from_millis(config.phase_timeout_ms.clamp(5_000, 60_000));
    let start = Instant::now();
    let deadline = start + timeout;
    let total = Arc::new(AtomicU64::new(0));
    let reserved = Arc::new(AtomicU64::new(0));
    let target_connections = config.max_connections.clamp(1, CONNECTIONS_MAX);
    let initial_connections = target_connections.min(CONNECTIONS_DEFAULT);
    let request_bytes = (cap / u64::from(initial_connections)).max(1);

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
        spawn_connection(&mut tasks, &shared);
    }
    let mut active = initial_connections;
    let mut peak_connections = initial_connections;
    let mut adaptive_done = initial_connections >= target_connections;

    let mut samples: Vec<f64> = Vec::with_capacity(700);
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
                    let partial = summarize_throughput(&samples).map(|s| s.median_bps);
                    emit(on_progress, ProgressUpdate {
                        phase: Phase::Finishing,
                        elapsed_ms: start.elapsed().as_millis() as u64,
                        instant_bps: 0.0,
                        bytes_so_far: total.load(Ordering::Relaxed),
                        connections_active: active,
                        data_cap_bytes: cap,
                        partial_bps: partial,
                        loaded_ping_us: None,
                    });
                    return Err(CoreError::Cancelled);
                }
                let now = Instant::now();
                let bytes_now = total.load(Ordering::Relaxed);
                let dt = now.duration_since(last_tick).as_secs_f64().max(0.001);
                let instant_bps = (bytes_now.saturating_sub(last_bytes) as f64) * 8.0 / dt;
                samples.push(instant_bps);
                last_bytes = bytes_now;
                last_tick = now;

                if !adaptive_done && initial_connections < target_connections
                    && now.duration_since(start) >= Duration::from_millis(1_500)
                    && bytes_now < cap
                {
                    let extra = target_connections - initial_connections;
                    for _ in 0..extra {
                        spawn_connection(&mut tasks, &shared);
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
                        phase: Phase::Download,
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
                        return Err(CoreError::Timeout { phase: Phase::Download });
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
        return Err(first_error.unwrap_or(CoreError::ServerUnreachable {
            server: config.server_id.clone(),
        }));
    }
    let summary =
        summarize_throughput(&samples).ok_or_else(|| CoreError::internal("throughput_stats"))?;
    let result = DownloadResult {
        server_id: endpoint.server_id.clone(),
        server_city: endpoint.city.clone(),
        download_bps: summary.median_bps.max(0.0) as u64,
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
            instant_bps: result.download_bps as f64,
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

/// Stage 01 placeholder kept for error mapping smoke tests.
pub fn run_placeholder(_cfg: &DownloadConfig) -> Result<DownloadResult, CoreError> {
    Err(CoreError::Unsupported {
        feature: "throughput_engine_stage_06".into(),
    })
}

pub fn validate_config(cfg: &DownloadConfig) -> Result<(), CoreError> {
    cfg.validate()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn placeholder_is_typed_unsupported() {
        let err = run_placeholder(&DownloadConfig::default()).unwrap_err();
        assert_eq!(err.numeric_code(), 1009);
    }

    #[test]
    fn config_validation_bounds() {
        assert!(DownloadConfig::default().validate().is_ok());
        let bad_conn = DownloadConfig {
            max_connections: 9,
            ..DownloadConfig::default()
        };
        assert!(bad_conn.validate().is_err());
        let bad_timeout = DownloadConfig {
            phase_timeout_ms: 100,
            ..DownloadConfig::default()
        };
        assert!(bad_timeout.validate().is_err());
        let bad_server = DownloadConfig {
            server_id: "evil.example".to_owned(),
            ..DownloadConfig::default()
        };
        assert!(bad_server.validate().is_err());
    }

    #[test]
    fn bundled_server_is_allowlisted() {
        let s = resolve_server("cloudflare").unwrap();
        assert_eq!(s.id, "cloudflare");
        assert!(s.endpoint.tls);
        assert_eq!(s.endpoint.port, 443);
    }
}
