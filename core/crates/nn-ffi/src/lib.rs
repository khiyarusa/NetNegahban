#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-ffi` — the ONLY UniFFI boundary crate. Thin wrappers, no business logic.
//!
//! Every exported entry wraps its body in `catch_ffi` so a panic never crosses into
//! Kotlin; a caught panic becomes `CoreError::Internal` with stable code `panic.ffi`.
//! Schema version is checked by Kotlin at startup; additive changes bump minor,
//! breaking changes bump major.

use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::OnceLock;

use nn_core::{CoreError as DomainError, PermissionKind as DomainPermission, Phase as DomainPhase};
use nn_measure::SpeedMode;

uniffi::setup_scaffolding!();

/// FFI-visible mirror of `nn_core::CoreError` (stable variants + codes).
/// `nn-core` stays free of UniFFI scaffolding; `From<DomainError>` is exhaustive and
/// tested for code parity, so there is still a single taxonomy crossing the boundary.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Error)]
pub enum CoreError {
    Cancelled,
    InvalidInput { field: String, code: String },
    NoNetwork,
    DnsFailure { resolver: String },
    Timeout { phase: Phase },
    ServerUnreachable { server: String },
    ServerRefused { server: String, status: u16 },
    CaptivePortalSuspected,
    PermissionMissing { kind: PermissionKind },
    Unsupported { feature: String },
    RateLimitedLocal,
    Internal { code: String },
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum Phase {
    SelectingServer,
    Ping,
    Download,
    Upload,
    Finishing,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum PermissionKind {
    UsageAccess,
    Notifications,
    Location,
    PhoneState,
    NearbyWifi,
    ForegroundService,
}

impl std::fmt::Display for CoreError {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        write!(f, "CoreError({} {})", self.numeric_code(), self.i18n_key())
    }
}

impl std::error::Error for CoreError {}

impl From<DomainPhase> for Phase {
    fn from(p: DomainPhase) -> Self {
        match p {
            DomainPhase::SelectingServer => Self::SelectingServer,
            DomainPhase::Ping => Self::Ping,
            DomainPhase::Download => Self::Download,
            DomainPhase::Upload => Self::Upload,
            DomainPhase::Finishing => Self::Finishing,
        }
    }
}

impl From<DomainPermission> for PermissionKind {
    fn from(k: DomainPermission) -> Self {
        match k {
            DomainPermission::UsageAccess => Self::UsageAccess,
            DomainPermission::Notifications => Self::Notifications,
            DomainPermission::Location => Self::Location,
            DomainPermission::PhoneState => Self::PhoneState,
            DomainPermission::NearbyWifi => Self::NearbyWifi,
            DomainPermission::ForegroundService => Self::ForegroundService,
        }
    }
}

impl From<DomainError> for CoreError {
    fn from(e: DomainError) -> Self {
        match e {
            DomainError::Cancelled => Self::Cancelled,
            DomainError::InvalidInput { field, code } => Self::InvalidInput { field, code },
            DomainError::NoNetwork => Self::NoNetwork,
            DomainError::DnsFailure { resolver } => Self::DnsFailure { resolver },
            DomainError::Timeout { phase } => Self::Timeout {
                phase: phase.into(),
            },
            DomainError::ServerUnreachable { server } => Self::ServerUnreachable { server },
            DomainError::ServerRefused { server, status } => Self::ServerRefused { server, status },
            DomainError::CaptivePortalSuspected => Self::CaptivePortalSuspected,
            DomainError::PermissionMissing { kind } => {
                Self::PermissionMissing { kind: kind.into() }
            }
            DomainError::Unsupported { feature } => Self::Unsupported { feature },
            DomainError::RateLimitedLocal => Self::RateLimitedLocal,
            DomainError::Internal { code } => Self::Internal { code },
        }
    }
}

impl CoreError {
    /// Numeric error code mirrored from `nn_core::ErrorCode` (append-only).
    #[must_use]
    pub const fn numeric_code(&self) -> u16 {
        match self {
            Self::Cancelled => 1000,
            Self::InvalidInput { .. } => 1001,
            Self::NoNetwork => 1002,
            Self::DnsFailure { .. } => 1003,
            Self::Timeout { .. } => 1004,
            Self::ServerUnreachable { .. } => 1005,
            Self::ServerRefused { .. } => 1006,
            Self::CaptivePortalSuspected => 1007,
            Self::PermissionMissing { .. } => 1008,
            Self::Unsupported { .. } => 1009,
            Self::RateLimitedLocal => 1010,
            Self::Internal { .. } => 1099,
        }
    }

    #[must_use]
    pub const fn i18n_key(&self) -> &'static str {
        match self {
            Self::Cancelled => "error.cancelled",
            Self::InvalidInput { .. } => "error.invalid_input",
            Self::NoNetwork => "error.no_network",
            Self::DnsFailure { .. } => "error.dns_failure",
            Self::Timeout { .. } => "error.timeout",
            Self::ServerUnreachable { .. } => "error.server_unreachable",
            Self::ServerRefused { .. } => "error.server_refused",
            Self::CaptivePortalSuspected => "error.captive_portal",
            Self::PermissionMissing { .. } => "error.permission_missing",
            Self::Unsupported { .. } => "error.unsupported",
            Self::RateLimitedLocal => "error.rate_limited_local",
            Self::Internal { .. } => "error.internal",
        }
    }

    #[must_use]
    pub fn invalid(field: &str, code: &str) -> Self {
        Self::InvalidInput {
            field: field.to_owned(),
            code: code.to_owned(),
        }
    }

    #[must_use]
    pub fn internal(code: &str) -> Self {
        Self::Internal {
            code: code.to_owned(),
        }
    }
}

/// FFI schema version. Bump additive = minor in `ffi_schema_version_minor`; this value
/// is the major contract used by Kotlin at startup.
pub const FFI_SCHEMA_VERSION: u32 = 1;
pub const FFI_SCHEMA_MINOR: u32 = 0;

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum LogLevel {
    Off,
    Warn,
    Info,
    Debug,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct CoreConfig {
    pub log_level: LogLevel,
    /// 0 = auto clamp(2,4); else 1..=4.
    pub worker_threads: u32,
    pub weak_phone_mode: bool,
    pub data_saver: bool,
}

impl Default for CoreConfig {
    fn default() -> Self {
        Self {
            log_level: LogLevel::Warn,
            worker_threads: 0,
            weak_phone_mode: false,
            data_saver: false,
        }
    }
}

static CONFIG: OnceLock<CoreConfig> = OnceLock::new();

/// Run an FFI body catching panics so they never cross the boundary.
fn catch_ffi<T>(f: impl FnOnce() -> Result<T, CoreError>) -> Result<T, CoreError> {
    match catch_unwind(AssertUnwindSafe(f)) {
        Ok(result) => result,
        Err(_) => Err(CoreError::internal("panic.ffi")),
    }
}

/// Core library version (Cargo package version).
#[uniffi::export]
pub fn core_version() -> String {
    env!("CARGO_PKG_VERSION").to_owned()
}

/// Major FFI contract version checked by Kotlin at startup.
#[uniffi::export]
pub fn ffi_schema_version() -> u32 {
    FFI_SCHEMA_VERSION
}

/// Additive schema minor version.
#[uniffi::export]
pub fn ffi_schema_minor() -> u32 {
    FFI_SCHEMA_MINOR
}

/// Idempotent core initialisation. Validates config ranges; never allocates heavy runtime
/// at startup (runtime arrives with engines in stage 06).
#[uniffi::export]
pub fn init_core(config: CoreConfig) -> Result<(), CoreError> {
    catch_ffi(|| {
        if config.worker_threads > 4 {
            return Err(CoreError::invalid("worker_threads", "range_0_4"));
        }
        let _ = CONFIG.set(config);
        Ok(())
    })
}

/// Batched statistics summary for a slice of samples (no per-sample crossings).
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct StatsSummary {
    pub median: f64,
    pub p95: f64,
    pub p99: f64,
    pub samples: u32,
}

/// Validate and summarize at most 50 000 finite non-negative samples.
#[uniffi::export]
pub fn compute_stats_summary(samples: Vec<f64>) -> Result<StatsSummary, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::bounded_len(
            "samples",
            &samples,
            nn_core::error::validate::MAX_SAMPLES,
        )
        .map_err(CoreError::from)?;
        if samples.is_empty() {
            return Err(CoreError::invalid("samples", "empty"));
        }
        for v in &samples {
            nn_core::error::validate::finite_non_negative("sample", *v).map_err(CoreError::from)?;
        }
        let median = nn_stats::median(&samples)
            .ok_or_else(|| CoreError::invalid("samples", "median_unavailable"))?;
        let p95 = nn_stats::percentile(&samples, 0.95)
            .ok_or_else(|| CoreError::invalid("samples", "p95_unavailable"))?;
        let p99 = nn_stats::percentile(&samples, 0.99)
            .ok_or_else(|| CoreError::invalid("samples", "p99_unavailable"))?;
        Ok(StatsSummary {
            median,
            p95,
            p99,
            samples: u32::try_from(samples.len()).unwrap_or(u32::MAX),
        })
    })
}

/// Validate a speed-test connectivity probe stub to prove error mapping across FFI
/// before the real engine lands in stage 06.
#[uniffi::export]
pub fn engine_status() -> Result<String, CoreError> {
    catch_ffi(|| {
        let cfg = nn_measure::throughput::ThroughputConfig::default();
        nn_measure::throughput::validate_config(&cfg).map_err(CoreError::from)?;
        let _ = nn_measure::SpeedMode::Normal.data_cap_bytes();
        let _ = DomainPhase::Download;
        Err(CoreError::Unsupported {
            feature: "engines_stage_06".into(),
        })
    })
}

/// Supported speed-test modes, with Rust-enforced data caps in bytes. Kotlin never
/// hardcodes these numbers; the UI shows what Rust will enforce.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SpeedModeInfo {
    pub id: String,
    pub data_cap_bytes: u64,
}

#[uniffi::export]
pub fn speed_modes() -> Vec<SpeedModeInfo> {
    [SpeedMode::LowData, SpeedMode::Normal, SpeedMode::Full]
        .into_iter()
        .map(|m| SpeedModeInfo {
            id: m.id().to_owned(),
            data_cap_bytes: m.data_cap_bytes(),
        })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;
    use nn_core::CoreError as DomainErrorAlias;
    #[allow(unused_imports)]
    use nn_core::CoreError as _Unused;

    #[test]
    fn domain_and_ffi_error_codes_match() {
        let cases: Vec<DomainErrorAlias> = vec![
            DomainErrorAlias::Cancelled,
            DomainErrorAlias::invalid("x", "y"),
            DomainErrorAlias::NoNetwork,
            DomainErrorAlias::DnsFailure {
                resolver: "r".into(),
            },
            DomainErrorAlias::Timeout {
                phase: DomainPhase::Ping,
            },
            DomainErrorAlias::ServerUnreachable { server: "s".into() },
            DomainErrorAlias::ServerRefused {
                server: "s".into(),
                status: 503,
            },
            DomainErrorAlias::CaptivePortalSuspected,
            DomainErrorAlias::PermissionMissing {
                kind: DomainPermission::Location,
            },
            DomainErrorAlias::Unsupported {
                feature: "f".into(),
            },
            DomainErrorAlias::RateLimitedLocal,
            DomainErrorAlias::internal("i"),
        ];
        for d in cases {
            let mapped = CoreError::from(d.clone());
            assert_eq!(mapped.numeric_code(), d.numeric_code());
            assert_eq!(mapped.i18n_key(), d.i18n_key());
        }
    }

    #[test]
    fn version_is_stable() {
        assert_eq!(ffi_schema_version(), 1);
        assert_eq!(ffi_version_string(), "1.0");
        assert!(!core_version().is_empty());
    }

    fn ffi_version_string() -> String {
        format!("{}.{}", ffi_schema_version(), ffi_schema_minor())
    }

    #[test]
    fn panic_boundary_converts_to_internal() {
        let result: Result<u32, CoreError> = catch_ffi(|| {
            panic!("simulated panic inside FFI body");
        });
        let err = result.unwrap_err();
        assert_eq!(err.numeric_code(), 1099);
        assert_eq!(err.i18n_key(), "error.internal");
        assert_eq!(err, CoreError::internal("panic.ffi"));
    }

    #[test]
    fn init_core_validates_threads_and_is_idempotent() {
        let invalid = CoreConfig {
            worker_threads: 5,
            ..CoreConfig::default()
        };
        assert!(init_core(invalid).is_err());
        let ok = CoreConfig::default();
        assert!(init_core(ok.clone()).is_ok());
        assert!(init_core(ok).is_ok());
    }

    #[test]
    fn stats_summary_batches_and_validates() {
        let s = compute_stats_summary(vec![1.0, 2.0, 3.0, 4.0]).unwrap();
        assert_eq!(s.samples, 4);
        assert!((s.median - 2.5).abs() < 1e-9);
        assert!(compute_stats_summary(vec![]).is_err());
        assert!(compute_stats_summary(vec![f64::NAN]).is_err());
        assert!(compute_stats_summary(vec![-1.0]).is_err());
        assert!(compute_stats_summary(vec![1.0; 50_001]).is_err());
    }

    #[test]
    fn speed_modes_come_from_rust_truth() {
        let modes = speed_modes();
        assert_eq!(modes.len(), 3);
        assert_eq!(modes[0].data_cap_bytes, 5_000_000);
        assert_eq!(modes[2].data_cap_bytes, 100_000_000);
    }

    #[test]
    fn errors_map_across_boundary() {
        let err = engine_status().unwrap_err();
        assert_eq!(err.numeric_code(), 1009);
        assert_eq!(err.i18n_key(), "error.unsupported");
    }
}
