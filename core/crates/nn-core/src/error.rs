//! Single error taxonomy crossing FFI. Codes are append-only; snapshot-tested.

use std::fmt;

/// Stable numeric error codes. Never renumber; append only.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Hash)]
#[repr(u16)]
pub enum ErrorCode {
    Cancelled = 1000,
    InvalidInput = 1001,
    NoNetwork = 1002,
    DnsFailure = 1003,
    Timeout = 1004,
    ServerUnreachable = 1005,
    ServerRefused = 1006,
    CaptivePortalSuspected = 1007,
    PermissionMissing = 1008,
    Unsupported = 1009,
    RateLimitedLocal = 1010,
    ImportNotBundle = 1011,
    ImportNewerVersion = 1012,
    ImportCorrupt = 1013,
    ImportTooLarge = 1014,
    Internal = 1099,
}

impl ErrorCode {
    #[must_use]
    pub const fn as_u16(self) -> u16 {
        self as u16
    }

    /// Stable i18n key (Kotlin maps key + params to localized plain-language text).
    #[must_use]
    pub const fn i18n_key(self) -> &'static str {
        match self {
            Self::Cancelled => "error.cancelled",
            Self::InvalidInput => "error.invalid_input",
            Self::NoNetwork => "error.no_network",
            Self::DnsFailure => "error.dns_failure",
            Self::Timeout => "error.timeout",
            Self::ServerUnreachable => "error.server_unreachable",
            Self::ServerRefused => "error.server_refused",
            Self::CaptivePortalSuspected => "error.captive_portal",
            Self::PermissionMissing => "error.permission_missing",
            Self::Unsupported => "error.unsupported",
            Self::RateLimitedLocal => "error.rate_limited_local",
            Self::ImportNotBundle => "error.import_not_bundle",
            Self::ImportNewerVersion => "error.import_newer_version",
            Self::ImportCorrupt => "error.import_corrupt",
            Self::ImportTooLarge => "error.import_too_large",
            Self::Internal => "error.internal",
        }
    }

    #[must_use]
    pub const fn retryable(self) -> bool {
        matches!(
            self,
            Self::NoNetwork
                | Self::DnsFailure
                | Self::Timeout
                | Self::ServerUnreachable
                | Self::ServerRefused
                | Self::CaptivePortalSuspected
        )
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Phase {
    SelectingServer,
    Ping,
    Download,
    Upload,
    Finishing,
}

impl fmt::Display for Phase {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        let s = match self {
            Self::SelectingServer => "SelectingServer",
            Self::Ping => "Ping",
            Self::Download => "Download",
            Self::Upload => "Upload",
            Self::Finishing => "Finishing",
        };
        f.write_str(s)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum PermissionKind {
    UsageAccess,
    Notifications,
    Location,
    PhoneState,
    NearbyWifi,
    ForegroundService,
}

impl fmt::Display for PermissionKind {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        let s = match self {
            Self::UsageAccess => "usage_access",
            Self::Notifications => "notifications",
            Self::Location => "location",
            Self::PhoneState => "phone_state",
            Self::NearbyWifi => "nearby_wifi",
            Self::ForegroundService => "foreground_service",
        };
        f.write_str(s)
    }
}

/// The only error type crossing FFI. Display strings are English log text only and
/// never shown to users; Kotlin displays localized messages keyed by `code()`.
#[derive(Debug, Clone, PartialEq, Eq, thiserror::Error)]
pub enum CoreError {
    #[error("cancelled")]
    Cancelled,
    #[error("invalid input: {field} ({code})")]
    InvalidInput { field: String, code: String },
    #[error("no network")]
    NoNetwork,
    #[error("dns failure: {resolver}")]
    DnsFailure { resolver: String },
    #[error("timeout during {phase}")]
    Timeout { phase: Phase },
    #[error("server unreachable: {server}")]
    ServerUnreachable { server: String },
    #[error("server refused: {server} status {status}")]
    ServerRefused { server: String, status: u16 },
    #[error("captive portal suspected")]
    CaptivePortalSuspected,
    #[error("permission missing: {kind}")]
    PermissionMissing { kind: PermissionKind },
    #[error("unsupported: {feature}")]
    Unsupported { feature: String },
    #[error("rate limited locally")]
    RateLimitedLocal,
    #[error("import file is not a NetNegahban export")]
    ImportNotBundle,
    #[error("import file uses a newer schema version")]
    ImportNewerVersion,
    #[error("import file is corrupt")]
    ImportCorrupt,
    #[error("import file is too large")]
    ImportTooLarge,
    #[error("internal error: {code}")]
    Internal { code: String },
}

impl CoreError {
    #[must_use]
    pub const fn code(&self) -> ErrorCode {
        match self {
            Self::Cancelled => ErrorCode::Cancelled,
            Self::InvalidInput { .. } => ErrorCode::InvalidInput,
            Self::NoNetwork => ErrorCode::NoNetwork,
            Self::DnsFailure { .. } => ErrorCode::DnsFailure,
            Self::Timeout { .. } => ErrorCode::Timeout,
            Self::ServerUnreachable { .. } => ErrorCode::ServerUnreachable,
            Self::ServerRefused { .. } => ErrorCode::ServerRefused,
            Self::CaptivePortalSuspected => ErrorCode::CaptivePortalSuspected,
            Self::PermissionMissing { .. } => ErrorCode::PermissionMissing,
            Self::Unsupported { .. } => ErrorCode::Unsupported,
            Self::RateLimitedLocal => ErrorCode::RateLimitedLocal,
            Self::ImportNotBundle => ErrorCode::ImportNotBundle,
            Self::ImportNewerVersion => ErrorCode::ImportNewerVersion,
            Self::ImportCorrupt => ErrorCode::ImportCorrupt,
            Self::ImportTooLarge => ErrorCode::ImportTooLarge,
            Self::Internal { .. } => ErrorCode::Internal,
        }
    }

    #[must_use]
    pub fn numeric_code(&self) -> u16 {
        self.code().as_u16()
    }

    #[must_use]
    pub fn i18n_key(&self) -> &'static str {
        self.code().i18n_key()
    }

    #[must_use]
    pub fn retryable(&self) -> bool {
        self.code().retryable()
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

/// Input validation helpers shared by every FFI entry and parser.
pub mod validate {
    use super::CoreError;

    pub const MAX_ID_BYTES: usize = 128;
    pub const MAX_LABEL_BYTES: usize = 256;
    pub const MAX_SAMPLES: usize = 50_000;
    pub const MAX_IMPORT_BYTES: usize = 10 * 1024 * 1024;

    pub fn id(field: &str, value: &str) -> Result<(), CoreError> {
        if value.is_empty() || value.len() > MAX_ID_BYTES || value.chars().any(|c| c.is_control()) {
            return Err(CoreError::invalid(field, "id_length_or_chars"));
        }
        Ok(())
    }

    pub fn label(field: &str, value: &str) -> Result<(), CoreError> {
        if value.len() > MAX_LABEL_BYTES || value.chars().any(|c| c.is_control()) {
            return Err(CoreError::invalid(field, "label_length_or_chars"));
        }
        Ok(())
    }

    pub fn host(field: &str, value: &str) -> Result<(), CoreError> {
        if value.is_empty() || value.len() > 253 || value.chars().any(char::is_whitespace) {
            return Err(CoreError::invalid(field, "host_invalid"));
        }
        if !value
            .chars()
            .all(|c| c.is_ascii_alphanumeric() || matches!(c, '.' | '-' | ':' | '_' | '[' | ']'))
        {
            return Err(CoreError::invalid(field, "host_chars"));
        }
        Ok(())
    }

    pub fn finite_non_negative(field: &str, value: f64) -> Result<(), CoreError> {
        if !value.is_finite() || value < 0.0 {
            return Err(CoreError::invalid(field, "finite_non_negative"));
        }
        Ok(())
    }

    pub fn bounded_len<T>(field: &str, items: &[T], max: usize) -> Result<(), CoreError> {
        if items.len() > max {
            return Err(CoreError::invalid(field, "too_many_items"));
        }
        Ok(())
    }

    pub fn range_u32(field: &str, value: u32, min: u32, max: u32) -> Result<(), CoreError> {
        if value < min || value > max {
            return Err(CoreError::invalid(field, "out_of_range"));
        }
        Ok(())
    }
}

// Helpers so downstream crates can construct CoreError values ergonomically.
impl From<serde_json::Error> for CoreError {
    fn from(_: serde_json::Error) -> Self {
        Self::invalid("json", "malformed")
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn error_codes_are_stable_snapshot() {
        let snapshot = [
            (ErrorCode::Cancelled, 1000u16, "error.cancelled", false),
            (ErrorCode::InvalidInput, 1001, "error.invalid_input", false),
            (ErrorCode::NoNetwork, 1002, "error.no_network", true),
            (ErrorCode::DnsFailure, 1003, "error.dns_failure", true),
            (ErrorCode::Timeout, 1004, "error.timeout", true),
            (
                ErrorCode::ServerUnreachable,
                1005,
                "error.server_unreachable",
                true,
            ),
            (ErrorCode::ServerRefused, 1006, "error.server_refused", true),
            (
                ErrorCode::CaptivePortalSuspected,
                1007,
                "error.captive_portal",
                true,
            ),
            (
                ErrorCode::PermissionMissing,
                1008,
                "error.permission_missing",
                false,
            ),
            (ErrorCode::Unsupported, 1009, "error.unsupported", false),
            (
                ErrorCode::RateLimitedLocal,
                1010,
                "error.rate_limited_local",
                false,
            ),
            (
                ErrorCode::ImportNotBundle,
                1011,
                "error.import_not_bundle",
                false,
            ),
            (
                ErrorCode::ImportNewerVersion,
                1012,
                "error.import_newer_version",
                false,
            ),
            (
                ErrorCode::ImportCorrupt,
                1013,
                "error.import_corrupt",
                false,
            ),
            (
                ErrorCode::ImportTooLarge,
                1014,
                "error.import_too_large",
                false,
            ),
            (ErrorCode::Internal, 1099, "error.internal", false),
        ];
        for (variant, code, key, retryable) in snapshot {
            assert_eq!(variant.as_u16(), code);
            assert_eq!(variant.i18n_key(), key);
            assert_eq!(variant.retryable(), retryable);
        }
    }

    #[test]
    fn error_display_has_no_user_pii() {
        let e = CoreError::Timeout {
            phase: Phase::Download,
        };
        assert_eq!(e.to_string(), "timeout during Download");
        assert_eq!(e.numeric_code(), 1004);
        assert!(e.retryable());
    }

    #[test]
    fn validation_rejects_bad_inputs() {
        assert!(validate::host("server", "").is_err());
        assert!(validate::host("server", "bad host").is_err());
        assert!(validate::host("server", "speed.example.com").is_ok());
        assert!(validate::finite_non_negative("value", f64::NAN).is_err());
        assert!(validate::finite_non_negative("value", f64::INFINITY).is_err());
        assert!(validate::finite_non_negative("value", -1.0).is_err());
        assert!(validate::finite_non_negative("value", 0.0).is_ok());
        assert!(validate::id("id", "abc-123").is_ok());
        assert!(validate::id("id", &"x".repeat(200)).is_err());
        assert!(validate::bounded_len("samples", &[1, 2, 3], 2).is_err());
    }

    proptest::proptest! {
        #[test]
        fn validators_never_panic(s in ".*", x in proptest::num::f64::ANY) {
            let _ = validate::host("host", &s);
            let _ = validate::label("label", &s);
            let _ = validate::finite_non_negative("x", x);
        }
    }
}
