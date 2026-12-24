//! Lightweight TCP-connect latency probing used for idle baseline and loaded latency
//! during throughput phases. Method is labelled TCP connect in UI/help (not ICMP).

use std::sync::atomic::{AtomicU64, Ordering};
use std::sync::Arc;
use std::time::{Duration, Instant};

use nn_core::{CancelFlag, CoreError, Phase};
use tokio::net::TcpStream;

use crate::http::Endpoint;

pub async fn tcp_rtt_micros(
    endpoint: &Endpoint,
    timeout_ms: u64,
    cancel: Arc<CancelFlag>,
) -> Result<u64, CoreError> {
    if cancel.is_cancelled() {
        return Err(CoreError::Cancelled);
    }
    let address = format!("{}:{}", endpoint.host, endpoint.port);
    let started = Instant::now();
    let connect = TcpStream::connect(address);
    tokio::pin!(connect);
    let deadline = tokio::time::sleep(Duration::from_millis(timeout_ms));
    tokio::pin!(deadline);
    loop {
        let poll = tokio::time::sleep(Duration::from_millis(50));
        tokio::pin!(poll);
        tokio::select! {
            result = &mut connect => {
                return match result {
                    Ok(stream) => {
                        let _ = stream.set_nodelay(true);
                        let micros = started.elapsed().as_micros().min(u128::from(u64::MAX)) as u64;
                        Ok(micros)
                    }
                    Err(_) => Err(CoreError::ServerUnreachable { server: endpoint.server_id.clone() }),
                };
            }
            () = &mut deadline => {
                return Err(CoreError::Timeout { phase: Phase::Ping });
            }
            () = &mut poll => {
                if cancel.is_cancelled() {
                    return Err(CoreError::Cancelled);
                }
            }
        }
    }
}

/// Measure idle baseline with up to `probes` TCP connect samples; returns median micros.
pub async fn idle_ping_median_us(
    endpoint: &Endpoint,
    probes: u32,
    cancel: Arc<CancelFlag>,
) -> Option<u64> {
    let mut samples: Vec<u64> = Vec::with_capacity(probes as usize);
    for _ in 0..probes.max(1) {
        if cancel.is_cancelled() {
            return median_u64(&mut samples);
        }
        match tcp_rtt_micros(endpoint, 2_000, Arc::clone(&cancel)).await {
            Ok(v) => samples.push(v),
            Err(CoreError::Cancelled) => break,
            Err(_) => {}
        }
        tokio::time::sleep(Duration::from_millis(80)).await;
    }
    median_u64(&mut samples)
}

pub fn median_u64(samples: &mut [u64]) -> Option<u64> {
    if samples.is_empty() {
        return None;
    }
    samples.sort_unstable();
    let mid = samples.len() / 2;
    if samples.len() % 2 == 1 {
        Some(samples[mid])
    } else {
        Some((samples[mid - 1] + samples[mid]) / 2)
    }
}

/// Spawned background prober for loaded latency. Latest sample is exposed atomically
/// so the orchestrator can include it in progress updates without locking.
pub struct LoadedProber {
    stop: Arc<CancelFlag>,
    latest_us: Arc<AtomicU64>,
    samples: Arc<tokio::sync::Mutex<Vec<u64>>>,
    handle: tokio::task::JoinHandle<()>,
}

impl LoadedProber {
    pub fn start(endpoint: Endpoint, parent_cancel: Arc<CancelFlag>) -> Self {
        let stop = Arc::new(CancelFlag::new());
        let latest_us = Arc::new(AtomicU64::new(0));
        let samples = Arc::new(tokio::sync::Mutex::new(Vec::new()));
        let stop_task = Arc::clone(&stop);
        let latest_task = Arc::clone(&latest_us);
        let samples_task = Arc::clone(&samples);
        let handle = tokio::spawn(async move {
            loop {
                if stop_task.is_cancelled() || parent_cancel.is_cancelled() {
                    break;
                }
                match tcp_rtt_micros(&endpoint, 2_000, Arc::clone(&stop_task)).await {
                    Ok(value) => {
                        latest_task.store(value, Ordering::Relaxed);
                        samples_task.lock().await.push(value);
                    }
                    Err(CoreError::Cancelled) => break,
                    Err(_) => {}
                }
                tokio::time::sleep(Duration::from_millis(250)).await;
            }
        });
        Self {
            stop,
            latest_us,
            samples,
            handle,
        }
    }

    pub fn latest_us(&self) -> Option<u64> {
        let value = self.latest_us.load(Ordering::Relaxed);
        if value == 0 {
            None
        } else {
            Some(value)
        }
    }

    pub async fn finish(self) -> Option<u64> {
        self.stop.cancel();
        self.handle.abort();
        let mut guard = self.samples.lock().await;
        median_u64(&mut guard)
    }
}
