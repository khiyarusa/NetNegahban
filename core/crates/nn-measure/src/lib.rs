#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-measure` — measurement engines and the ONLY crate allowed to open sockets.
//!
//! Stage 01 defines deterministic transport traits and fakes; stages 06-09 implement
//! throughput, ping/jitter/loss and DNS engines. Network egress happens only from an
//! explicit user-started operation (or opt-in guardian check with strict data cap).

pub mod dns;
pub mod full;
pub mod http;
pub mod ping;
pub mod probe;
pub mod throughput;
pub mod upload;

use nn_core::{CoreError, Phase};

/// Mode caps enforced in Rust (docs/01 Appendix A.2).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SpeedMode {
    LowData,
    Normal,
    Full,
}

impl SpeedMode {
    #[must_use]
    pub const fn data_cap_bytes(self) -> u64 {
        match self {
            Self::LowData => 5_000_000,
            Self::Normal => 25_000_000,
            Self::Full => 100_000_000,
        }
    }

    #[must_use]
    pub const fn id(self) -> &'static str {
        match self {
            Self::LowData => "mode.low_data",
            Self::Normal => "mode.normal",
            Self::Full => "mode.full",
        }
    }
}

/// Phase timeout helper.
pub fn check_timeout_phase(phase: Phase) -> CoreError {
    CoreError::Timeout { phase }
}

/// A transport faked in tests and implemented with tokio in stages 06-09.
pub trait ProbeTransport: Send + Sync {
    fn name(&self) -> &'static str;
}

/// Deterministic fake transport for unit/property tests.
#[derive(Debug, Clone, Default)]
pub struct FakeTransport {
    pub label: String,
}

impl ProbeTransport for FakeTransport {
    fn name(&self) -> &'static str {
        if self.label.is_empty() {
            "fake"
        } else {
            "fake-labelled"
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn mode_caps_are_documented_values() {
        assert_eq!(SpeedMode::LowData.data_cap_bytes(), 5_000_000);
        assert_eq!(SpeedMode::Normal.data_cap_bytes(), 25_000_000);
        assert_eq!(SpeedMode::Full.data_cap_bytes(), 100_000_000);
    }

    #[test]
    fn fake_transport_is_labelled() {
        let t = FakeTransport::default();
        assert_eq!(t.name(), "fake");
    }
}
