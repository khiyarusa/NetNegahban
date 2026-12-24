//! Throughput engine (implemented stage 06-07). Skeleton in stage 01.
use crate::SpeedMode;
use nn_core::{BitsPerSecond, CoreError, Phase};

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DownloadResult {
    pub median_bps: BitsPerSecond,
    pub samples: u32,
    pub bytes_used: u64,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ThroughputConfig {
    pub mode: SpeedMode,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
}

impl Default for ThroughputConfig {
    fn default() -> Self {
        Self {
            mode: SpeedMode::Normal,
            max_connections: 4,
            phase_timeout_ms: 15_000,
        }
    }
}

/// Stage 01 skeleton: real engine arrives in stage 06.
pub fn run_placeholder(_cfg: &ThroughputConfig) -> Result<DownloadResult, CoreError> {
    Err(CoreError::Unsupported {
        feature: "throughput_engine_stage_06".into(),
    })
}

pub fn validate_config(cfg: &ThroughputConfig) -> Result<(), CoreError> {
    if !(1..=8).contains(&cfg.max_connections) {
        return Err(CoreError::invalid("max_connections", "range_1_8"));
    }
    if !(5_000..=60_000).contains(&cfg.phase_timeout_ms) {
        return Err(CoreError::invalid("phase_timeout_ms", "range_5000_60000"));
    }
    let _ = Phase::Download;
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn placeholder_is_typed_unsupported() {
        let err = run_placeholder(&ThroughputConfig::default()).unwrap_err();
        assert_eq!(err.numeric_code(), 1009);
    }

    #[test]
    fn config_validation_bounds() {
        let mut cfg = ThroughputConfig::default();
        assert!(validate_config(&cfg).is_ok());
        cfg.max_connections = 9;
        assert!(validate_config(&cfg).is_err());
        cfg.max_connections = 4;
        cfg.phase_timeout_ms = 100;
        assert!(validate_config(&cfg).is_err());
    }
}
