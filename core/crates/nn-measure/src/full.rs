//! Full speed-test orchestrator (stage 07): idle TCP latency baseline, download,
//! upload (optional/failable without losing download), loaded latency probes during
//! both phases, and bufferbloat grade computed from the worst delta over idle.

use std::sync::Arc;
use std::time::Duration;

use nn_core::{CancelFlag, CoreError, Phase};
use nn_stats::{grade_for_loaded_delta_ms, BufferbloatGrade};

use crate::http::Endpoint;
use crate::probe::{idle_ping_median_us, LoadedProber};
use crate::throughput::{
    download_async, DownloadConfig, DownloadResult, ProgressUpdate, UploadConfig,
};
use crate::upload::{upload_async, UploadResult};
use crate::SpeedMode;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct FullTestConfig {
    pub server_id: String,
    pub mode: SpeedMode,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
}

#[derive(Debug, Clone, PartialEq)]
pub struct FullTestResult {
    pub download: DownloadResult,
    pub upload_bps: Option<u64>,
    pub upload_samples: u32,
    pub upload_bytes: u64,
    pub upload_failed: bool,
    pub idle_ping_us: Option<u64>,
    pub loaded_down_us: Option<u64>,
    pub loaded_up_us: Option<u64>,
    pub bloat_delta_us: Option<u64>,
    pub grade: Option<BufferbloatGrade>,
}

pub async fn full_test_async<F>(
    endpoint: &Endpoint,
    config: &FullTestConfig,
    on_progress: &F,
    cancel: Arc<CancelFlag>,
) -> Result<FullTestResult, CoreError>
where
    F: Fn(ProgressUpdate) + Send + Sync,
{
    let idle = idle_ping_median_us(endpoint, 5, Arc::clone(&cancel)).await;

    let download_cfg = DownloadConfig {
        mode: config.mode,
        server_id: endpoint.server_id.clone(),
        max_connections: config.max_connections,
        phase_timeout_ms: config.phase_timeout_ms,
    };
    let download_prober = LoadedProber::start(endpoint.clone(), Arc::clone(&cancel));
    let download_progress = |mut update: ProgressUpdate| {
        update.loaded_ping_us = download_prober.latest_us();
        on_progress(update);
    };
    let download = match download_async(
        endpoint,
        &download_cfg,
        &download_progress,
        Arc::clone(&cancel),
    )
    .await
    {
        Ok(result) => result,
        Err(CoreError::Cancelled) => {
            let _ = download_prober.finish().await;
            let partial = summarize_partial(&download_cfg);
            on_progress(ProgressUpdate {
                phase: Phase::Finishing,
                elapsed_ms: 0,
                instant_bps: 0.0,
                bytes_so_far: 0,
                connections_active: 0,
                data_cap_bytes: config.mode.data_cap_bytes(),
                partial_bps: partial,
                loaded_ping_us: None,
            });
            return Err(CoreError::Cancelled);
        }
        Err(err) => {
            let _ = download_prober.finish().await;
            return Err(err);
        }
    };
    let loaded_down_us = download_prober.finish().await;

    let upload_cfg = UploadConfig {
        mode: config.mode,
        server_id: endpoint.server_id.clone(),
        max_connections: config.max_connections,
        phase_timeout_ms: config.phase_timeout_ms,
    };
    let upload_prober = LoadedProber::start(endpoint.clone(), Arc::clone(&cancel));
    let upload_progress = |mut update: ProgressUpdate| {
        update.loaded_ping_us = upload_prober.latest_us();
        on_progress(update);
    };
    let upload: Result<UploadResult, CoreError> =
        upload_async(endpoint, &upload_cfg, &upload_progress, Arc::clone(&cancel)).await;
    let loaded_up_us = upload_prober.finish().await;

    let (upload_bps, upload_samples, upload_bytes, upload_failed) = match upload {
        Ok(result) => (
            Some(result.upload_bps),
            result.samples,
            result.bytes_used,
            false,
        ),
        Err(CoreError::Cancelled) => {
            // Keep download result in the partial progress snapshot stream.
            on_progress(ProgressUpdate {
                phase: Phase::Finishing,
                elapsed_ms: download.duration_ms,
                instant_bps: download.download_bps as f64,
                bytes_so_far: download.bytes_used,
                connections_active: 0,
                data_cap_bytes: config.mode.data_cap_bytes(),
                partial_bps: Some(download.download_bps as f64),
                loaded_ping_us: None,
            });
            return Err(CoreError::Cancelled);
        }
        Err(_) => (None, 0, 0, true),
    };

    let delta_us = compute_bloat_delta_us(idle, loaded_down_us, loaded_up_us);
    let grade = delta_us.and_then(|us| grade_for_loaded_delta_ms(us as f64 / 1000.0));
    tokio::time::sleep(Duration::from_millis(1)).await;
    Ok(FullTestResult {
        download,
        upload_bps,
        upload_samples,
        upload_bytes,
        upload_failed,
        idle_ping_us: idle,
        loaded_down_us,
        loaded_up_us,
        bloat_delta_us: delta_us,
        grade,
    })
}

fn compute_bloat_delta_us(
    idle: Option<u64>,
    loaded_down: Option<u64>,
    loaded_up: Option<u64>,
) -> Option<u64> {
    let idle = idle?;
    let worst_loaded = match (loaded_down, loaded_up) {
        (Some(a), Some(b)) => Some(a.max(b)),
        (Some(a), None) => Some(a),
        (None, Some(b)) => Some(b),
        (None, None) => None,
    }?;
    Some(worst_loaded.saturating_sub(idle))
}

fn summarize_partial(cfg: &DownloadConfig) -> Option<f64> {
    let _ = cfg;
    None
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn bloat_delta_uses_worst_loaded_phase_over_idle() {
        assert_eq!(
            compute_bloat_delta_us(Some(10_000), Some(45_000), Some(80_000)),
            Some(70_000)
        );
        assert_eq!(
            compute_bloat_delta_us(Some(20_000), Some(15_000), None),
            Some(0)
        );
        assert_eq!(
            compute_bloat_delta_us(None, Some(50_000), Some(60_000)),
            None
        );
        assert_eq!(compute_bloat_delta_us(Some(10_000), None, None), None);
    }
}
