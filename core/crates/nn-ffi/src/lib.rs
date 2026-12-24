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
use nn_plan::{JalaliDate, PlanInput, PlanPresetId};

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
    ImportNotBundle,
    ImportNewerVersion,
    ImportCorrupt,
    ImportTooLarge,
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
            DomainError::ImportNotBundle => Self::ImportNotBundle,
            DomainError::ImportNewerVersion => Self::ImportNewerVersion,
            DomainError::ImportCorrupt => Self::ImportCorrupt,
            DomainError::ImportTooLarge => Self::ImportTooLarge,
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
            Self::ImportNotBundle => 1011,
            Self::ImportNewerVersion => 1012,
            Self::ImportCorrupt => 1013,
            Self::ImportTooLarge => 1014,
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
            Self::ImportNotBundle => "error.import_not_bundle",
            Self::ImportNewerVersion => "error.import_newer_version",
            Self::ImportCorrupt => "error.import_corrupt",
            Self::ImportTooLarge => "error.import_too_large",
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
pub const FFI_SCHEMA_MINOR: u32 = 18;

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
        let cfg = nn_measure::throughput::DownloadConfig::default();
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

// ---------------------------------------------------------------------------
// Live connection state reducer (stage 05). Single batched call per platform
// event; atomic state updates inside Rust; hysteresis smoothing stays in Rust.
// ---------------------------------------------------------------------------

use std::sync::Mutex;

use nn_core::connection::{
    ConnectionEvent as DomainEvent, ConnectionTransport as DomainTransport,
    QualityBand as DomainQuality, Rat as DomainRat, SignalReducer,
};

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ConnectionTransportFfi {
    Wifi,
    Mobile,
    Ethernet,
    None,
    Unknown,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum RatFfi {
    Gsm2g,
    Umts3g,
    Lte4g,
    Nr5g,
    Unknown,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum QualityBandFfi {
    Excellent,
    Good,
    Fair,
    Poor,
    Unknown,
    Offline,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ConnectionStateFfi {
    pub transport: ConnectionTransportFfi,
    pub operator_name: Option<String>,
    pub rat: RatFfi,
    pub signal_dbm: Option<i32>,
    pub signal_level: u8,
    pub metered: bool,
    pub roaming: bool,
    pub vpn: bool,
    pub captive_portal: bool,
    pub validated: bool,
    pub airplane_mode: bool,
    pub quality: QualityBandFfi,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Enum)]
pub enum ConnectionEventFfi {
    Transport {
        transport: ConnectionTransportFfi,
        metered: bool,
        vpn: bool,
        captive_portal: bool,
        validated: bool,
    },
    Telephony {
        operator_name: Option<String>,
        rat: RatFfi,
        signal_dbm: Option<i32>,
        signal_level: u8,
        roaming: bool,
    },
    AirplaneMode {
        enabled: bool,
    },
    Reset,
}

impl From<DomainTransport> for ConnectionTransportFfi {
    fn from(t: DomainTransport) -> Self {
        match t {
            DomainTransport::Wifi => Self::Wifi,
            DomainTransport::Mobile => Self::Mobile,
            DomainTransport::Ethernet => Self::Ethernet,
            DomainTransport::None => Self::None,
            DomainTransport::Unknown => Self::Unknown,
        }
    }
}

impl From<ConnectionTransportFfi> for DomainTransport {
    fn from(t: ConnectionTransportFfi) -> Self {
        match t {
            ConnectionTransportFfi::Wifi => Self::Wifi,
            ConnectionTransportFfi::Mobile => Self::Mobile,
            ConnectionTransportFfi::Ethernet => Self::Ethernet,
            ConnectionTransportFfi::None => Self::None,
            ConnectionTransportFfi::Unknown => Self::Unknown,
        }
    }
}

impl From<DomainRat> for RatFfi {
    fn from(r: DomainRat) -> Self {
        match r {
            DomainRat::Gsm2g => Self::Gsm2g,
            DomainRat::Umts3g => Self::Umts3g,
            DomainRat::Lte4g => Self::Lte4g,
            DomainRat::Nr5g => Self::Nr5g,
            DomainRat::Unknown => Self::Unknown,
        }
    }
}

impl From<RatFfi> for DomainRat {
    fn from(r: RatFfi) -> Self {
        match r {
            RatFfi::Gsm2g => Self::Gsm2g,
            RatFfi::Umts3g => Self::Umts3g,
            RatFfi::Lte4g => Self::Lte4g,
            RatFfi::Nr5g => Self::Nr5g,
            RatFfi::Unknown => Self::Unknown,
        }
    }
}

impl From<DomainQuality> for QualityBandFfi {
    fn from(q: DomainQuality) -> Self {
        match q {
            DomainQuality::Excellent => Self::Excellent,
            DomainQuality::Good => Self::Good,
            DomainQuality::Fair => Self::Fair,
            DomainQuality::Poor => Self::Poor,
            DomainQuality::Unknown => Self::Unknown,
            DomainQuality::Offline => Self::Offline,
        }
    }
}

fn state_to_ffi(s: &nn_core::ConnectionState) -> ConnectionStateFfi {
    ConnectionStateFfi {
        transport: s.transport.into(),
        operator_name: s.operator.clone(),
        rat: s.rat.into(),
        signal_dbm: s.signal_dbm,
        signal_level: s.signal_level,
        metered: s.metered,
        roaming: s.roaming,
        vpn: s.vpn,
        captive_portal: s.captive_portal,
        validated: s.validated,
        airplane_mode: s.airplane_mode,
        quality: s.quality.into(),
    }
}

fn event_from_ffi(e: ConnectionEventFfi) -> DomainEvent {
    match e {
        ConnectionEventFfi::Transport {
            transport,
            metered,
            vpn,
            captive_portal,
            validated,
        } => DomainEvent::Transport {
            transport: transport.into(),
            metered,
            vpn,
            captive_portal,
            validated,
        },
        ConnectionEventFfi::Telephony {
            operator_name,
            rat,
            signal_dbm,
            signal_level,
            roaming,
        } => DomainEvent::Telephony {
            operator: operator_name,
            rat: rat.into(),
            signal_dbm,
            signal_level,
            roaming,
        },
        ConnectionEventFfi::AirplaneMode { enabled } => DomainEvent::AirplaneMode { enabled },
        ConnectionEventFfi::Reset => DomainEvent::Reset,
    }
}

/// Stateful connection reducer exported to Kotlin. Platform callbacks map to events
/// (low-rate, event-driven) and Rust owns smoothing/hysteresis and quality bands.
#[derive(uniffi::Object)]
pub struct ConnectionReducer {
    inner: Mutex<SignalReducer>,
}

#[uniffi::export]
impl ConnectionReducer {
    #[uniffi::constructor]
    pub fn new(hysteresis_samples: u8, hysteresis_ms: u64) -> Self {
        Self {
            inner: Mutex::new(SignalReducer::new(nn_core::connection::Hysteresis {
                required_samples: hysteresis_samples.max(1),
                min_hold_micros: hysteresis_ms.saturating_mul(1_000),
            })),
        }
    }

    pub fn apply(
        &self,
        event: ConnectionEventFfi,
        now_micros: u64,
    ) -> Result<ConnectionStateFfi, CoreError> {
        catch_ffi(|| {
            let mut guard = self
                .inner
                .lock()
                .map_err(|_| CoreError::internal("connection_lock"))?;
            let state = guard.apply(event_from_ffi(event), now_micros);
            Ok(state_to_ffi(&state))
        })
    }

    pub fn state(&self) -> Result<ConnectionStateFfi, CoreError> {
        catch_ffi(|| {
            let guard = self
                .inner
                .lock()
                .map_err(|_| CoreError::internal("connection_lock"))?;
            Ok(state_to_ffi(guard.state()))
        })
    }

    pub fn reset(&self) -> Result<ConnectionStateFfi, CoreError> {
        catch_ffi(|| {
            let mut guard = self
                .inner
                .lock()
                .map_err(|_| CoreError::internal("connection_lock"))?;
            guard.reset();
            Ok(state_to_ffi(guard.state()))
        })
    }
}

// ---------------------------------------------------------------------------
// Speed test (stage 06 download; upload/loaded latency extend in stage 07).
// ---------------------------------------------------------------------------

use std::sync::Arc;

use nn_core::CancelFlag as DomainCancelFlag;
use nn_measure::throughput::{self as throughput_engine, DownloadConfig, ProgressUpdate};
use nn_measure::SpeedMode as DomainSpeedMode;

#[derive(uniffi::Object)]
pub struct CancelToken {
    flag: Arc<DomainCancelFlag>,
}

#[uniffi::export]
impl CancelToken {
    #[uniffi::constructor]
    pub fn new() -> Self {
        Self {
            flag: Arc::new(DomainCancelFlag::new()),
        }
    }

    pub fn cancel(&self) {
        self.flag.cancel();
    }

    pub fn is_cancelled(&self) -> bool {
        self.flag.is_cancelled()
    }
}

impl Default for CancelToken {
    fn default() -> Self {
        Self::new()
    }
}

/// Idempotent free-function cancel kept for the canonical FFI contract.
#[uniffi::export]
pub fn cancel(token: Arc<CancelToken>) {
    token.flag.cancel();
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum SpeedModeFfi {
    LowData,
    Normal,
    Full,
}

impl From<SpeedModeFfi> for DomainSpeedMode {
    fn from(mode: SpeedModeFfi) -> Self {
        match mode {
            SpeedModeFfi::LowData => Self::LowData,
            SpeedModeFfi::Normal => Self::Normal,
            SpeedModeFfi::Full => Self::Full,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SpeedTestConfig {
    pub server_id: String,
    pub mode: SpeedModeFfi,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
    pub metered_confirmed: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ConfidenceFfi {
    High,
    Medium,
    Low,
}

impl From<nn_stats::Confidence> for ConfidenceFfi {
    fn from(c: nn_stats::Confidence) -> Self {
        match c {
            nn_stats::Confidence::High => Self::High,
            nn_stats::Confidence::Medium => Self::Medium,
            nn_stats::Confidence::Low => Self::Low,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ProgressSnapshot {
    pub phase: Phase,
    pub elapsed_ms: u64,
    pub instant_bps: u64,
    pub bytes_so_far: u64,
    pub connections_active: u32,
    pub data_cap_bytes: u64,
    /// Present when a cancelled partial result has at least one steady window.
    pub partial_bps: Option<u64>,
    /// Latest loaded-latency probe (TCP connect, microseconds) during download/upload.
    pub loaded_ping_us: Option<u64>,
}

#[uniffi::export(callback_interface)]
pub trait ProgressSink: Send + Sync {
    fn on_progress(&self, snapshot: ProgressSnapshot);
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SpeedTestResult {
    pub server_id: String,
    pub server_city: String,
    pub download_bps: u64,
    pub samples: u32,
    pub bytes_used: u64,
    pub duration_ms: u64,
    pub confidence: ConfidenceFfi,
    pub connections_peak: u32,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ServerInfo {
    pub id: String,
    pub name_key: String,
    pub city: String,
    pub host: String,
    pub protocol: String,
    pub tls: bool,
}

#[uniffi::export]
pub fn list_servers() -> Vec<ServerInfo> {
    throughput_engine::bundled_servers()
        .into_iter()
        .map(|s| ServerInfo {
            id: s.id,
            name_key: s.name_key,
            city: s.city,
            host: s.endpoint.host,
            protocol: if s.endpoint.tls { "https" } else { "http" }.to_owned(),
            tls: s.endpoint.tls,
        })
        .collect()
}

fn progress_ffi(u: ProgressUpdate) -> ProgressSnapshot {
    ProgressSnapshot {
        phase: u.phase.into(),
        elapsed_ms: u.elapsed_ms,
        instant_bps: u.instant_bps.max(0.0) as u64,
        bytes_so_far: u.bytes_so_far,
        connections_active: u.connections_active,
        data_cap_bytes: u.data_cap_bytes,
        partial_bps: u.partial_bps.map(|v| v.max(0.0) as u64),
        loaded_ping_us: u.loaded_ping_us,
    }
}

#[uniffi::export]
pub fn run_speed_test(
    config: SpeedTestConfig,
    progress: Box<dyn ProgressSink>,
    cancel: Arc<CancelToken>,
) -> Result<SpeedTestResult, CoreError> {
    catch_ffi(|| {
        if !config.metered_confirmed {
            return Err(CoreError::invalid(
                "metered_confirmed",
                "data_use_confirmation_required",
            ));
        }
        let download_cfg = DownloadConfig {
            mode: config.mode.into(),
            server_id: config.server_id,
            max_connections: config.max_connections,
            phase_timeout_ms: config.phase_timeout_ms,
        };
        let sink = |u: ProgressUpdate| progress.on_progress(progress_ffi(u));
        let result = throughput_engine::run_download(&download_cfg, sink, Arc::clone(&cancel.flag))
            .map_err(CoreError::from)?;
        Ok(SpeedTestResult {
            server_id: result.server_id,
            server_city: result.server_city,
            download_bps: result.download_bps,
            samples: result.samples,
            bytes_used: result.bytes_used,
            duration_ms: result.duration_ms,
            confidence: result.confidence.into(),
            connections_peak: result.connections_peak,
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FullSpeedTestConfig {
    pub server_id: String,
    pub mode: SpeedModeFfi,
    pub max_connections: u32,
    pub phase_timeout_ms: u64,
    pub metered_confirmed: bool,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum BufferbloatGradeFfi {
    A,
    B,
    C,
    D,
    E,
    F,
}

impl From<nn_stats::BufferbloatGrade> for BufferbloatGradeFfi {
    fn from(g: nn_stats::BufferbloatGrade) -> Self {
        match g {
            nn_stats::BufferbloatGrade::A => Self::A,
            nn_stats::BufferbloatGrade::B => Self::B,
            nn_stats::BufferbloatGrade::C => Self::C,
            nn_stats::BufferbloatGrade::D => Self::D,
            nn_stats::BufferbloatGrade::E => Self::E,
            nn_stats::BufferbloatGrade::F => Self::F,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FullSpeedTestResult {
    pub server_id: String,
    pub server_city: String,
    pub download_bps: u64,
    pub download_samples: u32,
    pub upload_bps: Option<u64>,
    pub upload_samples: u32,
    pub upload_bytes: u64,
    pub upload_failed: bool,
    pub bytes_used: u64,
    pub duration_ms: u64,
    pub confidence: ConfidenceFfi,
    pub connections_peak: u32,
    pub idle_ping_us: Option<u64>,
    pub loaded_down_us: Option<u64>,
    pub loaded_up_us: Option<u64>,
    pub bloat_delta_us: Option<u64>,
    pub grade: Option<BufferbloatGradeFfi>,
}

#[uniffi::export]
pub fn run_full_speed_test(
    config: FullSpeedTestConfig,
    progress: Box<dyn ProgressSink>,
    cancel: Arc<CancelToken>,
) -> Result<FullSpeedTestResult, CoreError> {
    catch_ffi(|| {
        if !config.metered_confirmed {
            return Err(CoreError::invalid(
                "metered_confirmed",
                "data_use_confirmation_required",
            ));
        }
        let server =
            throughput_engine::resolve_server(&config.server_id).map_err(CoreError::from)?;
        let download_cfg = DownloadConfig {
            mode: config.mode.into(),
            server_id: config.server_id.clone(),
            max_connections: config.max_connections,
            phase_timeout_ms: config.phase_timeout_ms,
        };
        download_cfg.validate().map_err(CoreError::from)?;
        let full_cfg = nn_measure::full::FullTestConfig {
            server_id: config.server_id,
            mode: config.mode.into(),
            max_connections: config.max_connections,
            phase_timeout_ms: config.phase_timeout_ms,
        };
        let rt = throughput_engine::shared_runtime()
            .ok_or_else(|| CoreError::internal("runtime_init"))?;
        let sink = |u: ProgressUpdate| progress.on_progress(progress_ffi(u));
        let result = rt
            .block_on(nn_measure::full::full_test_async(
                &server.endpoint,
                &full_cfg,
                &sink,
                Arc::clone(&cancel.flag),
            ))
            .map_err(CoreError::from)?;
        Ok(FullSpeedTestResult {
            server_id: result.download.server_id,
            server_city: result.download.server_city,
            download_bps: result.download.download_bps,
            download_samples: result.download.samples,
            upload_bps: result.upload_bps,
            upload_samples: result.upload_samples,
            upload_bytes: result.upload_bytes,
            upload_failed: result.upload_failed,
            bytes_used: result.download.bytes_used,
            duration_ms: result.download.duration_ms,
            confidence: result.download.confidence.into(),
            connections_peak: result.download.connections_peak,
            idle_ping_us: result.idle_ping_us,
            loaded_down_us: result.loaded_down_us,
            loaded_up_us: result.loaded_up_us,
            bloat_delta_us: result.bloat_delta_us,
            grade: result.grade.map(Into::into),
        })
    })
}

// ---------------------------------------------------------------------------
// Ping / jitter / loss session (stage 08).
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ProbeMethodFfi {
    Icmp,
    UdpEcho,
    TcpConnect,
}

impl From<nn_measure::ping::ProbeMethod> for ProbeMethodFfi {
    fn from(m: nn_measure::ping::ProbeMethod) -> Self {
        match m {
            nn_measure::ping::ProbeMethod::Icmp => Self::Icmp,
            nn_measure::ping::ProbeMethod::UdpEcho => Self::UdpEcho,
            nn_measure::ping::ProbeMethod::TcpConnect => Self::TcpConnect,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PingConfigFfi {
    pub target_label: String,
    pub host: String,
    pub port: u16,
    pub count: u32,
    pub interval_ms: u64,
    pub timeout_ms: u64,
    pub prefer_udp: Option<bool>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PingSampleFfi {
    pub seq: u32,
    pub rtt_us: Option<u64>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PingResultFfi {
    pub target_label: String,
    pub host: String,
    pub method: ProbeMethodFfi,
    pub sent: u32,
    pub received: u32,
    pub loss_bp: u16,
    pub min_us: Option<u64>,
    pub p50_us: Option<u64>,
    pub p95_us: Option<u64>,
    pub max_us: Option<u64>,
    pub jitter_us: Option<f64>,
    pub samples: Vec<PingSampleFfi>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct PingProgressFfi {
    pub seq: u32,
    pub total: u32,
    pub rtt_us: Option<u64>,
    pub method: ProbeMethodFfi,
    pub received: u32,
    pub sent: u32,
}

#[uniffi::export(callback_interface)]
pub trait PingProgressSink: Send + Sync {
    fn on_ping(&self, progress: PingProgressFfi);
}

#[uniffi::export]
pub fn run_ping_session(
    config: PingConfigFfi,
    progress: Box<dyn PingProgressSink>,
    cancel: Arc<CancelToken>,
) -> Result<PingResultFfi, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::host("host", &config.host).map_err(CoreError::from)?;
        nn_core::error::validate::label("target_label", &config.target_label)
            .map_err(CoreError::from)?;
        let engine_cfg = nn_measure::ping::PingConfig {
            target_label: config.target_label,
            host: config.host,
            port: config.port,
            count: config.count,
            interval_ms: config.interval_ms,
            timeout_ms: config.timeout_ms,
            prefer_udp: config.prefer_udp,
        };
        engine_cfg.validate().map_err(CoreError::from)?;
        let sink = |p: nn_measure::ping::PingProgress| {
            progress.on_ping(PingProgressFfi {
                seq: p.seq,
                total: p.total,
                rtt_us: p.rtt_us,
                method: p.method.into(),
                received: p.received,
                sent: p.sent,
            });
        };
        let result = nn_measure::ping::run_ping(&engine_cfg, sink, Arc::clone(&cancel.flag))
            .map_err(CoreError::from)?;
        Ok(PingResultFfi {
            target_label: result.target_label,
            host: result.host,
            method: result.method.into(),
            sent: result.sent,
            received: result.received,
            loss_bp: result.loss_bp,
            min_us: result.min_us,
            p50_us: result.p50_us,
            p95_us: result.p95_us,
            max_us: result.max_us,
            jitter_us: result.jitter_us,
            samples: result
                .samples
                .into_iter()
                .map(|s| PingSampleFfi {
                    seq: s.seq,
                    rtt_us: s.rtt_us,
                })
                .collect(),
        })
    })
}

// ---------------------------------------------------------------------------
// DNS benchmark (stage 09).
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ResolverInfoFfi {
    pub id: String,
    pub name_key: String,
    pub purpose_key: String,
    pub privacy_key: String,
    pub address: String,
    pub protocol: String,
}

#[uniffi::export]
pub fn list_resolvers() -> Vec<ResolverInfoFfi> {
    nn_measure::dns::resolver_catalogue()
        .into_iter()
        .map(|r| ResolverInfoFfi {
            id: r.id,
            name_key: r.name_key,
            purpose_key: r.purpose_key,
            privacy_key: r.privacy_key,
            address: format!("{}:{}", r.ip, r.port),
            protocol: "udp+tcp".to_owned(),
        })
        .collect()
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DnsConfigFfi {
    pub resolver_ids: Vec<String>,
    pub rounds: u32,
    pub timeout_ms: u64,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum DnsMethodFfi {
    Udp,
    TcpFallback,
    Skipped,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct DnsResolverResultFfi {
    pub resolver_id: String,
    pub method: DnsMethodFfi,
    pub median_us: Option<u64>,
    pub worst_us: Option<u64>,
    pub successes: u32,
    pub failures: u32,
    pub hijack_suspected: bool,
    pub skipped_reason: Option<String>,
}

#[uniffi::export]
pub fn run_dns_benchmark(
    config: DnsConfigFfi,
    cancel: Arc<CancelToken>,
) -> Result<Vec<DnsResolverResultFfi>, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::bounded_len("resolver_ids", &config.resolver_ids, 8)
            .map_err(CoreError::from)?;
        let engine_cfg = nn_measure::dns::DnsConfig {
            resolver_ids: config.resolver_ids,
            rounds: config.rounds,
            timeout_ms: config.timeout_ms,
        };
        engine_cfg.validate().map_err(CoreError::from)?;
        let results = nn_measure::dns::run_benchmark(&engine_cfg, Arc::clone(&cancel.flag))
            .map_err(CoreError::from)?;
        Ok(results
            .into_iter()
            .map(|r| DnsResolverResultFfi {
                resolver_id: r.resolver_id,
                method: match r.method {
                    nn_measure::dns::DnsMethod::Udp => DnsMethodFfi::Udp,
                    nn_measure::dns::DnsMethod::TcpFallback => DnsMethodFfi::TcpFallback,
                    nn_measure::dns::DnsMethod::Skipped => DnsMethodFfi::Skipped,
                },
                median_us: r.median_us,
                worst_us: r.worst_us,
                successes: r.successes,
                failures: r.failures,
                hijack_suspected: r.hijack_suspected,
                skipped_reason: r.skipped_reason,
            })
            .collect())
    })
}

// ---------------------------------------------------------------------------
// Usage ranking (stage 10).
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct UsageAppFfi {
    pub package_name: String,
    pub total_bytes: u64,
    pub foreground_bytes: u64,
    pub background_bytes: u64,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct RankedAppFfi {
    pub package_name: String,
    pub total_bytes: u64,
    pub foreground_bytes: u64,
    pub background_bytes: u64,
    pub share_bp: u16,
    pub rank: u32,
    pub spike: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct UsageSummaryFfi {
    pub apps_total_bytes: u64,
    pub device_total_bytes: u64,
    pub reconciliation_diff_bytes: i64,
    pub ranked: Vec<RankedAppFfi>,
}

#[uniffi::export]
pub fn rank_usage_apps(
    apps: Vec<UsageAppFfi>,
    device_total_bytes: u64,
    median_app_bytes: u64,
) -> Result<UsageSummaryFfi, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::bounded_len("apps", &apps, 5000).map_err(CoreError::from)?;
        let inputs: Vec<nn_stats::usage::AppUsageInput> = apps
            .into_iter()
            .filter_map(|a| {
                if a.package_name.is_empty() || a.package_name.len() > 256 {
                    None
                } else {
                    Some(nn_stats::usage::AppUsageInput {
                        package_name: a.package_name,
                        total_bytes: a.total_bytes,
                        foreground_bytes: a.foreground_bytes,
                        background_bytes: a.background_bytes,
                    })
                }
            })
            .collect();
        let summary = nn_stats::usage::rank_usage(&inputs, device_total_bytes, median_app_bytes);
        Ok(UsageSummaryFfi {
            apps_total_bytes: summary.apps_total_bytes,
            device_total_bytes: summary.device_total_bytes,
            reconciliation_diff_bytes: summary.reconciliation_diff_bytes,
            ranked: summary
                .ranked
                .into_iter()
                .map(|r| RankedAppFfi {
                    package_name: r.package_name,
                    total_bytes: r.total_bytes,
                    foreground_bytes: r.foreground_bytes,
                    background_bytes: r.background_bytes,
                    share_bp: r.share_bp,
                    rank: r.rank,
                    spike: r.spike,
                })
                .collect(),
        })
    })
}

// ---------------------------------------------------------------------------
// Plan model, Jalali conversion and pace prediction (stage 11).
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct JalaliDateFfi {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct GregorianDateFfi {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PlanPresetFfi {
    pub id: String,
    pub name_key: String,
    pub template_volume_bytes: u64,
    pub template_period_days: u16,
    pub night_start_hour: u8,
    pub night_end_hour: u8,
    pub night_volume_bytes: u64,
    pub guidance_key: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct PlanInputFfi {
    pub volume_bytes: u64,
    pub rollover_bytes: u64,
    pub rollover_cap_bytes: u64,
    pub used_bytes: u64,
    pub manual_offset_bytes: i64,
    pub period_days: u16,
    pub elapsed_days: u16,
    pub night_volume_bytes: u64,
    pub night_used_bytes: u64,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct PlanStatusFfi {
    pub effective_volume_bytes: u64,
    pub effective_used_bytes: u64,
    pub remaining_bytes: u64,
    pub days_left: u16,
    pub daily_pace_bytes: u64,
    pub predicted_days_to_empty: u16,
    pub required_daily_bytes: u64,
    pub exhausted: bool,
    pub predicted_end_year: i32,
    pub predicted_end_month: u8,
    pub predicted_end_day: u8,
}

fn preset_id_str(id: PlanPresetId) -> &'static str {
    match id {
        PlanPresetId::Mci => "mci",
        PlanPresetId::Irancell => "irancell",
        PlanPresetId::Rightel => "rightel",
        PlanPresetId::ShatelMobile => "shatel_mobile",
    }
}

fn to_jalali_ffi(d: JalaliDate) -> JalaliDateFfi {
    JalaliDateFfi {
        year: d.year,
        month: d.month,
        day: d.day,
    }
}

#[uniffi::export]
pub fn list_plan_presets() -> Vec<PlanPresetFfi> {
    nn_plan::plan_presets()
        .into_iter()
        .map(|p| PlanPresetFfi {
            id: preset_id_str(p.id).to_owned(),
            name_key: p.name_key.to_owned(),
            template_volume_bytes: p.template_volume_bytes,
            template_period_days: p.template_period_days,
            night_start_hour: p.night_start_hour,
            night_end_hour: p.night_end_hour,
            night_volume_bytes: p.night_volume_bytes,
            guidance_key: p.guidance_key.to_owned(),
        })
        .collect()
}

#[uniffi::export]
pub fn gregorian_to_jalali_date(year: i32, month: u8, day: u8) -> Result<JalaliDateFfi, CoreError> {
    catch_ffi(|| {
        nn_plan::gregorian_to_jalali(year, month, day)
            .map(to_jalali_ffi)
            .ok_or_else(|| CoreError::invalid("date", "gregorian_out_of_range"))
    })
}

#[uniffi::export]
pub fn jalali_to_gregorian_date(
    year: i32,
    month: u8,
    day: u8,
) -> Result<GregorianDateFfi, CoreError> {
    catch_ffi(|| {
        nn_plan::jalali_to_gregorian(year, month, day)
            .map(|g| GregorianDateFfi {
                year: g.year,
                month: g.month,
                day: g.day,
            })
            .ok_or_else(|| CoreError::invalid("date", "jalali_out_of_range"))
    })
}

#[uniffi::export]
pub fn compute_plan_status(
    input: PlanInputFfi,
    today_year: i32,
    today_month: u8,
    today_day: u8,
) -> Result<PlanStatusFfi, CoreError> {
    catch_ffi(|| {
        if input.period_days == 0 || input.period_days > 400 {
            return Err(CoreError::invalid("period_days", "range_1_400"));
        }
        if input.elapsed_days > input.period_days {
            return Err(CoreError::invalid("elapsed_days", "exceeds_period"));
        }
        if input.volume_bytes == 0 {
            return Err(CoreError::invalid("volume_bytes", "empty"));
        }
        let today_jdn = nn_plan::g2d(today_year, today_month, today_day);
        let status = nn_plan::compute_plan_status(
            PlanInput {
                volume_bytes: input.volume_bytes,
                rollover_bytes: input.rollover_bytes,
                rollover_cap_bytes: input.rollover_cap_bytes,
                used_bytes: input.used_bytes,
                manual_offset_bytes: input.manual_offset_bytes,
                period_days: input.period_days,
                elapsed_days: input.elapsed_days,
                night_volume_bytes: input.night_volume_bytes,
                night_used_bytes: input.night_used_bytes,
            },
            today_jdn,
        );
        let end = nn_plan::d2j(status.predicted_end_jdn)
            .ok_or_else(|| CoreError::invalid("date", "prediction_out_of_range"))?;
        Ok(PlanStatusFfi {
            effective_volume_bytes: status.effective_volume_bytes,
            effective_used_bytes: status.effective_used_bytes,
            remaining_bytes: status.remaining_bytes,
            days_left: status.days_left,
            daily_pace_bytes: status.daily_pace_bytes,
            predicted_days_to_empty: status.predicted_days_to_empty,
            required_daily_bytes: status.required_daily_bytes,
            exhausted: status.exhausted,
            predicted_end_year: end.year,
            predicted_end_month: end.month,
            predicted_end_day: end.day,
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PlanWarningEventFfi {
    pub id: String,
    pub kind: String,
    pub threshold_percent: u8,
    pub deliver_notification: bool,
    pub quiet_suppressed: bool,
    pub critical: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PlanWarningsFfi {
    pub events: Vec<PlanWarningEventFfi>,
    pub new_thresholds: Vec<u8>,
    pub pace_fired: bool,
}

#[uniffi::export]
#[allow(clippy::too_many_arguments)]
pub fn evaluate_plan_warnings(
    input: PlanInputFfi,
    today_year: i32,
    today_month: u8,
    today_day: u8,
    plan_key: String,
    enabled: bool,
    thresholds: Vec<u32>,
    pace_warning: bool,
    quiet_start_hour: u8,
    quiet_end_hour: u8,
    already_warned: Vec<u32>,
    pace_warned: bool,
    now_hour: u8,
) -> Result<PlanWarningsFfi, CoreError> {
    catch_ffi(|| {
        if input.period_days == 0 || input.period_days > 400 || input.volume_bytes == 0 {
            return Err(CoreError::invalid("plan", "range"));
        }
        let domain = PlanInput {
            volume_bytes: input.volume_bytes,
            rollover_bytes: input.rollover_bytes,
            rollover_cap_bytes: input.rollover_cap_bytes,
            used_bytes: input.used_bytes,
            manual_offset_bytes: input.manual_offset_bytes,
            period_days: input.period_days,
            elapsed_days: input.elapsed_days,
            night_volume_bytes: input.night_volume_bytes,
            night_used_bytes: input.night_used_bytes,
        };
        let settings = nn_plan::WarningSettings {
            enabled,
            thresholds: thresholds
                .into_iter()
                .filter(|t| (1..=100).contains(t))
                .map(|t| t as u8)
                .collect(),
            pace_warning,
            quiet_start_hour: quiet_start_hour.min(23),
            quiet_end_hour: quiet_end_hour.min(23),
        };
        let warned: Vec<u8> = already_warned
            .into_iter()
            .filter(|t| (0..=100).contains(t))
            .map(|t| t as u8)
            .collect();
        let today_jdn = nn_plan::g2d(today_year, today_month, today_day);
        let out = nn_plan::evaluate_warnings(
            domain,
            today_jdn,
            &plan_key,
            &settings,
            &warned,
            pace_warned,
            now_hour.min(23),
        );
        Ok(PlanWarningsFfi {
            events: out
                .events
                .into_iter()
                .map(|e| PlanWarningEventFfi {
                    id: e.id,
                    kind: e.kind.to_owned(),
                    threshold_percent: e.threshold_percent,
                    deliver_notification: e.deliver_notification,
                    quiet_suppressed: e.quiet_suppressed,
                    critical: e.critical,
                })
                .collect(),
            new_thresholds: out.new_thresholds,
            pace_fired: out.pace_fired,
        })
    })
}

/// Aggregate day-keyed usage values into buckets (stage 13 chart series).
#[uniffi::export]
pub fn aggregate_series_buckets(values: Vec<u64>, bucket_days: u32) -> Vec<u64> {
    let pairs: Vec<(u32, u64)> = values
        .into_iter()
        .enumerate()
        .map(|(i, v)| (u32::try_from(i).unwrap_or(u32::MAX), v))
        .collect();
    nn_stats::series::bucket_days(&pairs, bucket_days.clamp(1, 400))
}

#[uniffi::export]
pub fn downsample_series(values: Vec<u64>, max_points: u32) -> Vec<u64> {
    nn_stats::series::downsample_max(&values, max_points as usize)
}

#[uniffi::export]
pub fn series_trend_percent(previous: f64, current: f64) -> Option<f64> {
    nn_stats::series::trend_percent(previous, current)
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct WifiNetworkFfi {
    pub id: String,
    pub channel: u8,
    pub frequency_mhz: u16,
    pub signal_dbm: i32,
    pub width_mhz: u16,
    pub is_own: bool,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ChannelScoreFfi {
    pub channel: u8,
    pub band: String,
    pub congestion: f64,
    pub own_network: bool,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct WifiAnalysisFfi {
    pub scores: Vec<ChannelScoreFfi>,
    pub recommended_channel: u8,
    pub recommended_band: String,
    pub confidence: f64,
    pub reason: String,
}

#[uniffi::export]
pub fn analyze_wifi_channels(networks: Vec<WifiNetworkFfi>) -> Result<WifiAnalysisFfi, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::bounded_len("networks", &networks, 500)
            .map_err(CoreError::from)?;
        let inputs: Vec<nn_core::wifi::WifiNetwork> = networks
            .into_iter()
            .filter(|n| {
                n.channel >= 1 && n.channel <= 196 && n.signal_dbm >= -120 && n.signal_dbm <= 0
            })
            .map(|n| nn_core::wifi::WifiNetwork {
                id: n.id,
                channel: n.channel,
                frequency_mhz: n.frequency_mhz,
                signal_dbm: n.signal_dbm,
                width_mhz: n.width_mhz,
                is_own: n.is_own,
            })
            .collect();
        let out = nn_core::wifi::analyze_channels(&inputs);
        Ok(WifiAnalysisFfi {
            scores: out
                .scores
                .into_iter()
                .map(|s| ChannelScoreFfi {
                    channel: s.channel,
                    band: s.band.to_owned(),
                    congestion: s.congestion,
                    own_network: s.own_network,
                })
                .collect(),
            recommended_channel: out.recommended_channel,
            recommended_band: out.recommended_band.to_owned(),
            confidence: out.confidence,
            reason: out.reason.to_owned(),
        })
    })
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SignalSampleFfi {
    pub rsrp_dbm: Option<i32>,
    pub rsrq_db: Option<i32>,
    pub sinr_db: Option<f32>,
    pub level: Option<u8>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct SignalAnalysisFfi {
    pub verdict: String,
    pub rsrp_band: String,
    pub rsrq_band: String,
    pub sinr_band: String,
    pub level_band: String,
}

#[uniffi::export]
pub fn analyze_signal(sample: SignalSampleFfi) -> Result<SignalAnalysisFfi, CoreError> {
    catch_ffi(|| {
        let s = nn_core::signal::SignalSample {
            rsrp_dbm: sample.rsrp_dbm.filter(|v| (-160..=-20).contains(v)),
            rsrq_db: sample.rsrq_db.filter(|v| (-40..=0).contains(v)),
            sinr_db: sample
                .sinr_db
                .filter(|v| v.is_finite() && (-50.0..=60.0).contains(v)),
            level: sample.level.map(|l| l.min(4)),
        };
        Ok(SignalAnalysisFfi {
            verdict: nn_core::signal::verdict(&s).as_str().to_owned(),
            rsrp_band: s.rsrp_dbm.map_or("unknown".into(), |v| {
                nn_core::signal::band_rsrp(v).as_str().to_owned()
            }),
            rsrq_band: s.rsrq_db.map_or("unknown".into(), |v| {
                nn_core::signal::band_rsrq(v).as_str().to_owned()
            }),
            sinr_band: s.sinr_db.map_or("unknown".into(), |v| {
                nn_core::signal::band_sinr(v).as_str().to_owned()
            }),
            level_band: s.level.map_or("unknown".into(), |v| {
                nn_core::signal::band_level(v).as_str().to_owned()
            }),
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct OutageSampleFfi {
    pub now_ms: u64,
    pub transport_none: bool,
    pub validated: bool,
    pub captive_portal: bool,
    pub signal_poor: bool,
    pub foreground: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct OutageEpisodeFfi {
    pub id: String,
    pub kind: String,
    pub start_ms: u64,
    pub end_ms: Option<u64>,
    pub inferred: bool,
}

#[uniffi::export]
pub fn detect_outage_episodes(
    samples: Vec<OutageSampleFfi>,
    gap_threshold_ms: u64,
) -> Result<Vec<OutageEpisodeFfi>, CoreError> {
    catch_ffi(|| {
        nn_core::error::validate::bounded_len("samples", &samples, 10_000)
            .map_err(CoreError::from)?;
        let domain: Vec<nn_core::outage::OutageSample> = samples
            .into_iter()
            .map(|s| nn_core::outage::OutageSample {
                now_ms: s.now_ms,
                transport_none: s.transport_none,
                validated: s.validated,
                captive_portal: s.captive_portal,
                signal_poor: s.signal_poor,
                foreground: s.foreground,
            })
            .collect();
        Ok(nn_core::outage::detect_episodes(&domain, gap_threshold_ms)
            .into_iter()
            .map(|e| OutageEpisodeFfi {
                id: e.id,
                kind: e.kind.to_owned(),
                start_ms: e.start_ms,
                end_ms: e.end_ms,
                inferred: e.inferred,
            })
            .collect())
    })
}

// ---------------------------------------------------------------------------
// Battery-safe guardian sampling policy (stage 21). Local checks only.
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct MonitorPolicyInputFfi {
    pub screen_on: bool,
    pub charging: bool,
    pub battery_saver: bool,
    pub low_battery: bool,
    pub weak_phone: bool,
    pub roaming: bool,
    pub transport: String,
    pub saver_mode: bool,
    pub quiet_start_hour: u8,
    pub quiet_end_hour: u8,
    pub now_hour: u8,
    pub samples_today: u32,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct MonitorPolicyFfi {
    pub next_check_ms: u64,
    pub max_local_samples_per_day: u32,
    pub local_sample_allowed: bool,
    pub network_probe_budget_bytes: u64,
    pub alerts_paused: bool,
}

#[uniffi::export]
pub fn compute_monitor_policy(input: MonitorPolicyInputFfi) -> MonitorPolicyFfi {
    let transport = match input.transport.as_str() {
        "wifi" => nn_core::monitor_policy::MonitorTransport::Wifi,
        "mobile" => nn_core::monitor_policy::MonitorTransport::Mobile,
        "ethernet" => nn_core::monitor_policy::MonitorTransport::Ethernet,
        "none" => nn_core::monitor_policy::MonitorTransport::None,
        _ => nn_core::monitor_policy::MonitorTransport::Unknown,
    };
    let out =
        nn_core::monitor_policy::monitor_policy(nn_core::monitor_policy::MonitorPolicyInput {
            screen_on: input.screen_on,
            charging: input.charging,
            battery_saver: input.battery_saver,
            low_battery: input.low_battery,
            weak_phone: input.weak_phone,
            roaming: input.roaming,
            transport,
            mode: if input.saver_mode {
                nn_core::monitor_policy::MonitorMode::Saver
            } else {
                nn_core::monitor_policy::MonitorMode::Normal
            },
            quiet_start_hour: input.quiet_start_hour.min(23),
            quiet_end_hour: input.quiet_end_hour.min(23),
            now_hour: input.now_hour.min(23),
            samples_today: input.samples_today,
        });
    MonitorPolicyFfi {
        next_check_ms: out.next_check_ms,
        max_local_samples_per_day: out.max_local_samples_per_day,
        local_sample_allowed: out.local_sample_allowed,
        network_probe_budget_bytes: out.network_probe_budget_bytes,
        alerts_paused: out.alerts_paused,
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DiagnosisInputFfi {
    pub transport: String,
    pub validated: bool,
    pub captive_portal: bool,
    pub vpn: bool,
    pub roaming: bool,
    pub data_saver: bool,
    pub signal_poor: bool,
    pub wifi_congested: bool,
    pub dns_failing: bool,
    pub dns_slow: bool,
    pub ping_high_us: Option<u64>,
    pub jitter_high: bool,
    pub packet_loss_bp: Option<u32>,
    pub background_consumer: Option<String>,
    pub busy_hour: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DiagnosisEvidenceFfi {
    pub code: String,
    pub value: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DiagnosisCauseFfi {
    pub cause_id: String,
    pub confidence: String,
    pub evidence: Vec<DiagnosisEvidenceFfi>,
    pub fix_step_ids: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct DiagnosisReportFfi {
    pub healthy: bool,
    pub causes: Vec<DiagnosisCauseFfi>,
}

#[uniffi::export]
pub fn diagnose_network(input: DiagnosisInputFfi) -> Result<DiagnosisReportFfi, CoreError> {
    catch_ffi(|| {
        let transport = match input.transport.as_str() {
            "wifi" => nn_diagnosis::TransportKind::Wifi,
            "mobile" => nn_diagnosis::TransportKind::Mobile,
            "ethernet" => nn_diagnosis::TransportKind::Ethernet,
            "none" => nn_diagnosis::TransportKind::None,
            _ => nn_diagnosis::TransportKind::Unknown,
        };
        let domain = nn_diagnosis::DiagnosisInput {
            transport,
            validated: input.validated,
            captive_portal: input.captive_portal,
            vpn: input.vpn,
            roaming: input.roaming,
            data_saver: input.data_saver,
            signal_poor: input.signal_poor,
            wifi_congested: input.wifi_congested,
            dns_failing: input.dns_failing,
            dns_slow: input.dns_slow,
            ping_high_us: input.ping_high_us.filter(|v| *v <= 60_000_000),
            jitter_high: input.jitter_high,
            packet_loss_bp: input.packet_loss_bp.map(|v| v.min(10_000) as u16),
            background_consumer: input.background_consumer.filter(|s| s.len() <= 256),
            busy_hour: input.busy_hour,
        };
        let report = nn_diagnosis::diagnose(&domain, 0);
        Ok(DiagnosisReportFfi {
            healthy: report.healthy,
            causes: report
                .causes
                .into_iter()
                .map(|c| DiagnosisCauseFfi {
                    cause_id: c.cause_id,
                    confidence: match c.confidence {
                        nn_diagnosis::ConfidenceLevel::High => "high".into(),
                        nn_diagnosis::ConfidenceLevel::Medium => "medium".into(),
                        nn_diagnosis::ConfidenceLevel::Low => "low".into(),
                    },
                    evidence: c
                        .evidence
                        .into_iter()
                        .map(|e| DiagnosisEvidenceFfi {
                            code: e.code,
                            value: e.value,
                        })
                        .collect(),
                    fix_step_ids: c.fix_step_ids,
                })
                .collect(),
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct RecommendationFfi {
    pub id: String,
    pub rationale_cause_ids: Vec<String>,
    pub expected_effect: String,
    pub effort: String,
    pub risk: String,
    pub step_ids: Vec<String>,
    pub deep_link_kind: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct RecommendationsFfi {
    pub primary: Vec<RecommendationFfi>,
    pub more: Vec<RecommendationFfi>,
}

#[uniffi::export]
pub fn recommend_network(input: DiagnosisInputFfi) -> Result<RecommendationsFfi, CoreError> {
    catch_ffi(|| {
        let transport = match input.transport.as_str() {
            "wifi" => nn_diagnosis::TransportKind::Wifi,
            "mobile" => nn_diagnosis::TransportKind::Mobile,
            "ethernet" => nn_diagnosis::TransportKind::Ethernet,
            "none" => nn_diagnosis::TransportKind::None,
            _ => nn_diagnosis::TransportKind::Unknown,
        };
        let domain = nn_diagnosis::DiagnosisInput {
            transport,
            validated: input.validated,
            captive_portal: input.captive_portal,
            vpn: input.vpn,
            roaming: input.roaming,
            data_saver: input.data_saver,
            signal_poor: input.signal_poor,
            wifi_congested: input.wifi_congested,
            dns_failing: input.dns_failing,
            dns_slow: input.dns_slow,
            ping_high_us: input.ping_high_us.filter(|v| *v <= 60_000_000),
            jitter_high: input.jitter_high,
            packet_loss_bp: input.packet_loss_bp.map(|v| v.min(10_000) as u16),
            background_consumer: input.background_consumer.filter(|s| s.len() <= 256),
            busy_hour: input.busy_hour,
        };
        let report = nn_diagnosis::diagnose(&domain, 0);
        let (primary, more) = nn_diagnosis::recommend_from_report(&report);
        let map = |r: nn_diagnosis::Recommendation| RecommendationFfi {
            id: r.id,
            rationale_cause_ids: r.rationale_cause_ids,
            expected_effect: r.expected_effect.to_owned(),
            effort: r.effort.to_owned(),
            risk: r.risk.to_owned(),
            step_ids: r.step_ids,
            deep_link_kind: r.deep_link_kind.to_owned(),
        };
        Ok(RecommendationsFfi {
            primary: primary.into_iter().map(map).collect(),
            more: more.into_iter().map(map).collect(),
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct GamingScoreFfi {
    pub score: u32,
    pub band: String,
    pub ping_component: u32,
    pub jitter_component: u32,
    pub loss_component: u32,
    pub spike_component: u32,
}

#[uniffi::export]
pub fn compute_gaming_score(
    ping_ms: f64,
    jitter_ms: f64,
    loss_bp: u16,
    spikes: u32,
    samples: u32,
) -> Result<GamingScoreFfi, CoreError> {
    catch_ffi(|| {
        if samples == 0 || samples > 100_000 {
            return Err(CoreError::invalid("samples", "range"));
        }
        if !ping_ms.is_finite() || !jitter_ms.is_finite() || ping_ms < 0.0 || jitter_ms < 0.0 {
            return Err(CoreError::invalid("metric", "finite_non_negative"));
        }
        let s = nn_stats::gaming_score(ping_ms, jitter_ms, loss_bp.min(10_000), spikes, samples)
            .ok_or_else(|| CoreError::invalid("metric", "range"))?;
        Ok(GamingScoreFfi {
            score: s.score,
            band: s.band.to_owned(),
            ping_component: s.ping_component,
            jitter_component: s.jitter_component,
            loss_component: s.loss_component,
            spike_component: s.spike_component,
        })
    })
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ReadinessItemFfi {
    pub id: String,
    pub score: u32,
    pub verdict: String,
    pub limiting_factor: String,
}

#[uniffi::export]
pub fn compute_readiness_scores(
    download_bps: u64,
    upload_bps: u64,
    ping_ms: f64,
    jitter_ms: f64,
    loss_bp: u16,
) -> Result<Vec<ReadinessItemFfi>, CoreError> {
    catch_ffi(|| {
        if !ping_ms.is_finite() || !jitter_ms.is_finite() || ping_ms < 0.0 || jitter_ms < 0.0 {
            return Err(CoreError::invalid("metric", "finite_non_negative"));
        }
        Ok(nn_stats::readiness_scores(
            download_bps.min(100_000_000_000),
            upload_bps.min(100_000_000_000),
            ping_ms,
            jitter_ms,
            loss_bp.min(10_000),
        )
        .into_iter()
        .map(|i| ReadinessItemFfi {
            id: i.id.to_owned(),
            score: i.score,
            verdict: i.verdict.to_owned(),
            limiting_factor: i.limiting_factor.to_owned(),
        })
        .collect())
    })
}

// ---------------------------------------------------------------------------
// Export/import schema v1 + CSV (stage 23). All validation and merge rules stay in Rust.
// ---------------------------------------------------------------------------

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportTestFfi {
    pub started_at_ms: u64,
    pub server_id: String,
    pub server_city: String,
    pub download_bps: u64,
    pub upload_bps: Option<u64>,
    pub ping_us: Option<u64>,
    pub samples: u32,
    pub bytes_used: u64,
    pub confidence: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportUsageDayFfi {
    pub epoch_day: u64,
    pub mobile_bytes: u64,
    pub wifi_bytes: u64,
    pub backfilled: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportPlanFfi {
    pub operator_id: String,
    pub volume_bytes: u64,
    pub rollover_bytes: u64,
    pub rollover_cap_bytes: u64,
    pub used_bytes: u64,
    pub manual_offset_bytes: i64,
    pub period_days: u32,
    pub elapsed_days: u32,
    pub night_start_hour: u8,
    pub night_end_hour: u8,
    pub night_volume_bytes: u64,
    pub night_used_bytes: u64,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportOutageFfi {
    pub id: String,
    pub kind: String,
    pub start_ms: u64,
    pub end_ms: Option<u64>,
    pub inferred: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportDiagnosisFfi {
    pub created_at_ms: u64,
    pub healthy: bool,
    pub primary_cause_id: Option<String>,
    pub cause_ids: Vec<String>,
    pub transport: String,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportSettingsFfi {
    pub language: String,
    pub numerals: String,
    pub warning_enabled: bool,
    pub warning_thresholds: Vec<u8>,
    pub pace_warning: bool,
    pub warning_quiet_start_hour: u8,
    pub warning_quiet_end_hour: u8,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ExportBundleInputFfi {
    pub exported_at_ms: u64,
    pub tests: Vec<ExportTestFfi>,
    pub usage_days: Vec<ExportUsageDayFfi>,
    pub plans: Vec<ExportPlanFfi>,
    pub outages: Vec<ExportOutageFfi>,
    pub diagnoses: Vec<ExportDiagnosisFfi>,
    pub settings: Option<ExportSettingsFfi>,
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct ImportOutcomeFfi {
    pub schema_version: u32,
    pub tests_added: u32,
    pub tests_duplicates: u32,
    pub usage_added: u32,
    pub usage_merged: u32,
    pub outages_added: u32,
    pub outages_duplicates: u32,
    pub diagnoses_added: u32,
    pub diagnoses_duplicates: u32,
    pub plan_updated: bool,
    pub settings_updated: bool,
    pub merged_json: String,
}

fn to_speed_record(t: ExportTestFfi) -> nn_core::export::ExportSpeedRecord {
    nn_core::export::ExportSpeedRecord {
        id: format!("t{}-{}-{}", t.started_at_ms, t.download_bps, t.samples),
        timestamp_ms: t.started_at_ms,
        server_id: t.server_id,
        server_city: t.server_city,
        download_bps: t.download_bps,
        upload_bps: t.upload_bps,
        samples: t.samples,
        bytes_used: t.bytes_used,
        duration_ms: 0,
        confidence: t.confidence,
        connections_peak: 0,
        idle_ping_us: t.ping_us,
        loaded_down_us: None,
        loaded_up_us: None,
        grade: None,
    }
}

fn to_export_usage(d: ExportUsageDayFfi) -> nn_core::export::ExportUsageDay {
    nn_core::export::ExportUsageDay {
        epoch_day: i64::try_from(d.epoch_day).unwrap_or(i64::MAX),
        mobile_bytes: d.mobile_bytes,
        wifi_bytes: d.wifi_bytes,
        backfilled: d.backfilled,
    }
}

fn to_export_bundle(input: ExportBundleInputFfi) -> nn_core::export::ExportBundle {
    let mut bundle = nn_core::export::ExportBundle::empty();
    bundle.speed_tests = input.tests.into_iter().map(to_speed_record).collect();
    bundle.usage_days = input.usage_days.into_iter().map(to_export_usage).collect();
    bundle.plans = input
        .plans
        .into_iter()
        .map(|p| nn_core::export::ExportPlan {
            operator_id: p.operator_id,
            volume_bytes: p.volume_bytes,
            rollover_bytes: p.rollover_bytes,
            rollover_cap_bytes: p.rollover_cap_bytes,
            used_bytes: p.used_bytes,
            manual_offset_bytes: p.manual_offset_bytes,
            period_days: u16::try_from(p.period_days).unwrap_or(u16::MAX),
            elapsed_days: u16::try_from(p.elapsed_days).unwrap_or(u16::MAX),
            night_start_hour: p.night_start_hour,
            night_end_hour: p.night_end_hour,
            night_volume_bytes: p.night_volume_bytes,
            night_used_bytes: p.night_used_bytes,
        })
        .collect();
    bundle.outages = input
        .outages
        .into_iter()
        .map(|o| nn_core::export::ExportOutage {
            id: o.id,
            kind: o.kind,
            start_ms: o.start_ms,
            end_ms: o.end_ms,
            inferred: o.inferred,
        })
        .collect();
    bundle.diagnoses = input
        .diagnoses
        .into_iter()
        .map(|d| nn_core::export::ExportDiagnosis {
            timestamp_ms: d.created_at_ms,
            healthy: d.healthy,
            cause_ids: if d.cause_ids.is_empty() {
                d.primary_cause_id.into_iter().collect()
            } else {
                d.cause_ids
            },
        })
        .collect();
    if let Some(s) = input.settings {
        bundle.settings = nn_core::export::ExportSettings {
            language: s.language.to_lowercase(),
            numerals: s.numerals.to_lowercase(),
        };
    }
    bundle
}

#[uniffi::export]
pub fn export_bundle_json(input: ExportBundleInputFfi) -> Result<String, CoreError> {
    catch_ffi(|| {
        let bundle = to_export_bundle(input);
        let bytes = nn_core::export::serialize_export(&bundle).map_err(CoreError::from)?;
        String::from_utf8(bytes).map_err(|_| CoreError::internal("export.utf8"))
    })
}

#[uniffi::export]
pub fn import_bundle_json(
    json: String,
    existing: ExportBundleInputFfi,
) -> Result<ImportOutcomeFfi, CoreError> {
    catch_ffi(|| {
        let incoming = nn_core::export::parse_import(json.as_bytes()).map_err(CoreError::from)?;
        let current = to_export_bundle(existing);
        let incoming_tests = incoming.speed_tests.len();
        let incoming_usage = incoming.usage_days.len();
        let incoming_outages = incoming.outages.len();
        let incoming_diagnoses = incoming.diagnoses.len();
        let merged = nn_core::export::merge_dedupe(&current, incoming);
        let merged_json =
            String::from_utf8(nn_core::export::serialize_export(&merged).map_err(CoreError::from)?)
                .map_err(|_| CoreError::internal("export.utf8"))?;
        let tests_added = merged
            .speed_tests
            .len()
            .saturating_sub(current.speed_tests.len());
        let usage_added = merged
            .usage_days
            .len()
            .saturating_sub(current.usage_days.len());
        let outages_added = merged.outages.len().saturating_sub(current.outages.len());
        let diagnoses_added = merged
            .diagnoses
            .len()
            .saturating_sub(current.diagnoses.len());
        Ok(ImportOutcomeFfi {
            schema_version: nn_core::export::EXPORT_SCHEMA_VERSION,
            tests_added: u32::try_from(tests_added).unwrap_or(u32::MAX),
            tests_duplicates: u32::try_from(incoming_tests.saturating_sub(tests_added))
                .unwrap_or(u32::MAX),
            usage_added: u32::try_from(usage_added).unwrap_or(u32::MAX),
            usage_merged: u32::try_from(incoming_usage.saturating_sub(usage_added))
                .unwrap_or(u32::MAX),
            outages_added: u32::try_from(outages_added).unwrap_or(u32::MAX),
            outages_duplicates: u32::try_from(incoming_outages.saturating_sub(outages_added))
                .unwrap_or(u32::MAX),
            diagnoses_added: u32::try_from(diagnoses_added).unwrap_or(u32::MAX),
            diagnoses_duplicates: u32::try_from(incoming_diagnoses.saturating_sub(diagnoses_added))
                .unwrap_or(u32::MAX),
            plan_updated: merged.plans != current.plans,
            settings_updated: merged.settings != current.settings,
            merged_json,
        })
    })
}

#[uniffi::export]
pub fn export_tests_csv(tests: Vec<ExportTestFfi>) -> Result<String, CoreError> {
    catch_ffi(|| {
        let mut bundle = nn_core::export::ExportBundle::empty();
        bundle.speed_tests = tests.into_iter().map(to_speed_record).collect();
        nn_core::export::validate_export(&bundle).map_err(CoreError::from)?;
        Ok(nn_core::export::speed_csv(&bundle.speed_tests))
    })
}

#[uniffi::export]
pub fn export_usage_csv(days: Vec<ExportUsageDayFfi>) -> Result<String, CoreError> {
    catch_ffi(|| {
        let mut bundle = nn_core::export::ExportBundle::empty();
        bundle.usage_days = days.into_iter().map(to_export_usage).collect();
        nn_core::export::validate_export(&bundle).map_err(CoreError::from)?;
        Ok(nn_core::export::usage_csv(&bundle.usage_days))
    })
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
            DomainErrorAlias::ImportNotBundle,
            DomainErrorAlias::ImportNewerVersion,
            DomainErrorAlias::ImportCorrupt,
            DomainErrorAlias::ImportTooLarge,
            DomainErrorAlias::internal("i"),
        ];
        for d in cases {
            let mapped = CoreError::from(d.clone());
            assert_eq!(mapped.numeric_code(), d.numeric_code());
            assert_eq!(mapped.i18n_key(), d.i18n_key());
        }
    }

    #[test]
    fn warnings_ffi_combined_and_quiet() {
        let input = PlanInputFfi {
            volume_bytes: 10_000_000_000,
            rollover_bytes: 0,
            rollover_cap_bytes: 0,
            used_bytes: 9_500_000_000,
            manual_offset_bytes: 0,
            period_days: 30,
            elapsed_days: 10,
            night_volume_bytes: 0,
            night_used_bytes: 0,
        };
        let out = evaluate_plan_warnings(
            input,
            2025,
            3,
            21,
            "p1".into(),
            true,
            vec![50, 80, 90, 100],
            true,
            23,
            7,
            vec![],
            true,
            2,
        )
        .unwrap();
        assert_eq!(out.events.len(), 1);
        assert_eq!(out.events[0].threshold_percent, 90);
        assert!(out.events[0].deliver_notification);
        assert!(!out.new_thresholds.is_empty());
    }

    #[test]
    fn series_ffi_buckets_preserve_totals() {
        let out = aggregate_series_buckets(vec![1, 2, 3, 4, 5, 6, 7, 8], 7);
        assert_eq!(out, vec![28, 8]);
        assert!(downsample_series(out, 1).len() == 1);
        assert_eq!(series_trend_percent(10.0, 12.0), Some(20.0));
    }

    #[test]
    fn wifi_ffi_analysis_scores_and_recommends() {
        let out = analyze_wifi_channels(vec![
            WifiNetworkFfi {
                id: "own".into(),
                channel: 6,
                frequency_mhz: 2437,
                signal_dbm: -55,
                width_mhz: 20,
                is_own: true,
            },
            WifiNetworkFfi {
                id: "b".into(),
                channel: 6,
                frequency_mhz: 2437,
                signal_dbm: -50,
                width_mhz: 20,
                is_own: false,
            },
        ])
        .unwrap();
        assert_eq!(out.recommended_band, "2.4ghz");
        assert!(out.scores.iter().any(|s| s.own_network && s.channel == 6));
    }

    #[test]
    fn signal_ffi_verdict_and_unavailable() {
        let out = analyze_signal(SignalSampleFfi {
            rsrp_dbm: Some(-80),
            rsrq_db: Some(-9),
            sinr_db: Some(22.0),
            level: Some(4),
        })
        .unwrap();
        assert_eq!(out.verdict, "strong");
        assert_eq!(out.sinr_band, "excellent");
        let missing = analyze_signal(SignalSampleFfi {
            rsrp_dbm: None,
            rsrq_db: None,
            sinr_db: None,
            level: None,
        })
        .unwrap();
        assert_eq!(missing.verdict, "unknown");
        assert_eq!(missing.rsrp_band, "unknown");
    }

    #[test]
    fn outage_ffi_detects_and_marks_inferred() {
        let out = detect_outage_episodes(
            vec![
                OutageSampleFfi {
                    now_ms: 0,
                    transport_none: false,
                    validated: true,
                    captive_portal: false,
                    signal_poor: false,
                    foreground: true,
                },
                OutageSampleFfi {
                    now_ms: 60_000,
                    transport_none: false,
                    validated: false,
                    captive_portal: false,
                    signal_poor: false,
                    foreground: true,
                },
                OutageSampleFfi {
                    now_ms: 61_000,
                    transport_none: false,
                    validated: true,
                    captive_portal: false,
                    signal_poor: false,
                    foreground: true,
                },
            ],
            30_000,
        )
        .unwrap();
        assert_eq!(out.len(), 1);
        assert_eq!(out[0].kind, "internet_loss");
        assert!(out[0].inferred);
    }

    #[test]
    fn diagnosis_ffi_ranks_causes() {
        let out = diagnose_network(DiagnosisInputFfi {
            transport: "wifi".into(),
            validated: true,
            captive_portal: false,
            vpn: false,
            roaming: false,
            data_saver: false,
            signal_poor: true,
            wifi_congested: true,
            dns_failing: true,
            dns_slow: false,
            ping_high_us: None,
            jitter_high: false,
            packet_loss_bp: None,
            background_consumer: None,
            busy_hour: false,
        })
        .unwrap();
        assert!(!out.healthy);
        assert!(out.causes.len() <= 5);
        assert!(!out.causes[0].fix_step_ids.is_empty());
    }

    #[test]
    fn recommendations_ffi_primary_cap() {
        let out = recommend_network(DiagnosisInputFfi {
            transport: "wifi".into(),
            validated: true,
            captive_portal: false,
            vpn: true,
            roaming: false,
            data_saver: false,
            signal_poor: true,
            wifi_congested: true,
            dns_failing: true,
            dns_slow: false,
            ping_high_us: None,
            jitter_high: false,
            packet_loss_bp: None,
            background_consumer: None,
            busy_hour: false,
        })
        .unwrap();
        assert_eq!(out.primary.len(), 3);
        assert!(!out.more.is_empty());
    }

    #[test]
    fn gaming_score_ffi_bands() {
        let out = compute_gaming_score(15.0, 3.0, 0, 0, 10).unwrap();
        assert!(out.score >= 85);
        assert_eq!(out.band, "excellent");
        assert!(compute_gaming_score(f64::NAN, 1.0, 0, 0, 10).is_err());
    }

    #[test]
    fn readiness_ffi_returns_limiting_factor() {
        let out = compute_readiness_scores(1_000_000, 200_000, 300.0, 90.0, 500).unwrap();
        assert_eq!(out.len(), 5);
        let call = out.iter().find(|i| i.id == "video_call").unwrap();
        assert_eq!(call.verdict, "not_ready");
        assert!(compute_readiness_scores(1, 1, f64::NAN, 1.0, 0).is_err());
    }

    #[test]
    fn export_ffi_round_trip_and_error_codes() {
        let input = ExportBundleInputFfi {
            exported_at_ms: 1000,
            tests: vec![ExportTestFfi {
                started_at_ms: 900,
                server_id: "cloudflare".into(),
                server_city: "تهران".into(),
                download_bps: 20_000_000,
                upload_bps: Some(5_000_000),
                ping_us: Some(20_000),
                samples: 12,
                bytes_used: 5_000_000,
                confidence: "HIGH".into(),
            }],
            usage_days: vec![ExportUsageDayFfi {
                epoch_day: 20_000,
                mobile_bytes: 1000,
                wifi_bytes: 2000,
                backfilled: false,
            }],
            plans: vec![],
            outages: vec![],
            diagnoses: vec![],
            settings: Some(ExportSettingsFfi {
                language: "PERSIAN".into(),
                numerals: "PERSIAN".into(),
                warning_enabled: true,
                warning_thresholds: vec![50, 80],
                pace_warning: true,
                warning_quiet_start_hour: 23,
                warning_quiet_end_hour: 7,
            }),
        };
        let json = export_bundle_json(input.clone()).unwrap();
        assert!(
            json.contains("\"schema\":\"netnegahban.export\"")
                || json.contains("\"schema\": \"netnegahban.export\"")
        );
        let outcome = import_bundle_json(json, input.clone()).unwrap();
        assert_eq!(outcome.schema_version, 1);
        assert_eq!(outcome.tests_added, 0);
        assert_eq!(outcome.tests_duplicates, 1);
        assert_eq!(outcome.usage_merged, 1);
        let err = import_bundle_json(
            "{\"app\":\"other\",\"schema_version\":1}".into(),
            ExportBundleInputFfi {
                exported_at_ms: 0,
                tests: vec![],
                usage_days: vec![],
                plans: vec![],
                outages: vec![],
                diagnoses: vec![],
                settings: None,
            },
        )
        .unwrap_err();
        assert_eq!(err.numeric_code(), 1011);
        assert_eq!(err.i18n_key(), "error.import_not_bundle");
        let csv = export_tests_csv(input.tests).unwrap();
        assert!(csv.contains("server_city"));
    }

    #[test]
    fn version_is_stable() {
        assert_eq!(ffi_schema_version(), 1);
        assert_eq!(ffi_version_string(), "1.18");
        assert!(!core_version().is_empty());
    }

    fn ffi_version_string() -> String {
        format!("{}.{}", ffi_schema_version(), ffi_schema_minor())
    }

    #[test]
    fn connection_reducer_ffi_applies_events_and_validates_hysteresis() {
        let reducer = ConnectionReducer::new(2, 1000);
        let s = reducer
            .apply(
                ConnectionEventFfi::Transport {
                    transport: ConnectionTransportFfi::Mobile,
                    metered: true,
                    vpn: false,
                    captive_portal: false,
                    validated: true,
                },
                0,
            )
            .unwrap();
        assert_eq!(s.transport, ConnectionTransportFfi::Mobile);
        assert_eq!(s.quality, QualityBandFfi::Unknown);
        let tele = ConnectionEventFfi::Telephony {
            operator_name: Some("Irancell".into()),
            rat: RatFfi::Nr5g,
            signal_dbm: Some(-80),
            signal_level: 4,
            roaming: false,
        };
        reducer.apply(tele.clone(), 1_000_000).unwrap();
        let s2 = reducer.apply(tele, 3_000_000).unwrap();
        assert_eq!(s2.rat, RatFfi::Nr5g);
        assert_eq!(s2.operator_name.as_deref(), Some("Irancell"));
        assert_eq!(s2.signal_level, 4);
        assert_eq!(s2.quality, QualityBandFfi::Excellent);
        let reset = reducer.reset().unwrap();
        assert_eq!(reset.quality, QualityBandFfi::Offline);
    }

    #[test]
    fn speed_test_requires_data_use_confirmation_and_valid_allowlist() {
        struct NullSink;
        impl ProgressSink for NullSink {
            fn on_progress(&self, _snapshot: ProgressSnapshot) {}
        }
        let token = Arc::new(CancelToken::new());
        let base = SpeedTestConfig {
            server_id: "cloudflare".to_owned(),
            mode: SpeedModeFfi::LowData,
            max_connections: 4,
            phase_timeout_ms: 5_000,
            metered_confirmed: false,
        };
        let err = run_speed_test(base.clone(), Box::new(NullSink), Arc::clone(&token)).unwrap_err();
        assert_eq!(err.numeric_code(), 1001);
        let bad_server = SpeedTestConfig {
            metered_confirmed: true,
            server_id: "evil.example".to_owned(),
            ..base
        };
        let err2 = run_speed_test(bad_server, Box::new(NullSink), Arc::clone(&token)).unwrap_err();
        assert_eq!(err2.numeric_code(), 1001);
        cancel(Arc::clone(&token));
        assert!(token.is_cancelled());
        let servers = list_servers();
        assert_eq!(servers.len(), 1);
        assert_eq!(servers[0].id, "cloudflare");
        assert!(servers[0].tls);
    }

    #[test]
    fn full_speed_test_validates_confirmation_and_server() {
        struct NullSink2;
        impl ProgressSink for NullSink2 {
            fn on_progress(&self, _snapshot: ProgressSnapshot) {}
        }
        let token = Arc::new(CancelToken::new());
        let base = FullSpeedTestConfig {
            server_id: "cloudflare".to_owned(),
            mode: SpeedModeFfi::Full,
            max_connections: 4,
            phase_timeout_ms: 5_000,
            metered_confirmed: false,
        };
        let err =
            run_full_speed_test(base.clone(), Box::new(NullSink2), Arc::clone(&token)).unwrap_err();
        assert_eq!(err.numeric_code(), 1001);
        let bad_server = FullSpeedTestConfig {
            metered_confirmed: true,
            server_id: "evil.example".to_owned(),
            ..base
        };
        let err2 = run_full_speed_test(
            bad_server,
            Box::new(NullSink2),
            Arc::new(CancelToken::new()),
        )
        .unwrap_err();
        assert_eq!(err2.numeric_code(), 1001);
    }

    #[test]
    fn ping_session_validates_host_and_rate_caps() {
        struct NullPing;
        impl PingProgressSink for NullPing {
            fn on_ping(&self, _progress: PingProgressFfi) {}
        }
        let token = Arc::new(CancelToken::new());
        let base = PingConfigFfi {
            target_label: "dns".to_owned(),
            host: "1.1.1.1".to_owned(),
            port: 53,
            count: 3,
            interval_ms: 200,
            timeout_ms: 500,
            prefer_udp: Some(true),
        };
        let bad_host = PingConfigFfi {
            host: "bad host".to_owned(),
            ..base.clone()
        };
        let err = run_ping_session(bad_host, Box::new(NullPing), Arc::clone(&token)).unwrap_err();
        assert_eq!(err.numeric_code(), 1001);
        let bad_rate = PingConfigFfi {
            interval_ms: 20,
            ..base
        };
        let err2 = run_ping_session(bad_rate, Box::new(NullPing), Arc::new(CancelToken::new()))
            .unwrap_err();
        assert_eq!(err2.numeric_code(), 1001);
    }

    #[test]
    fn dns_config_rejects_empty_or_huge_resolver_lists() {
        let token = Arc::new(CancelToken::new());
        let empty = DnsConfigFfi {
            resolver_ids: vec![],
            rounds: 2,
            timeout_ms: 1000,
        };
        let err = run_dns_benchmark(empty, Arc::clone(&token)).unwrap_err();
        assert_eq!(err.numeric_code(), 1001);
        let too_many = DnsConfigFfi {
            resolver_ids: vec!["cloudflare".into(); 9],
            rounds: 2,
            timeout_ms: 1000,
        };
        let err2 = run_dns_benchmark(too_many, Arc::new(CancelToken::new())).unwrap_err();
        assert_eq!(err2.numeric_code(), 1001);
        assert!(list_resolvers().iter().any(|r| r.id == "shecan"));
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
