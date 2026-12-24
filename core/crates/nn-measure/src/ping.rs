//! Ping/jitter/loss engine (implemented stage 08). Skeleton in stage 01.
use nn_core::CoreError;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ProbeMethod {
    Icmp,
    UdpEcho,
    TcpConnect,
}

impl ProbeMethod {
    #[must_use]
    pub const fn id(self) -> &'static str {
        match self {
            Self::Icmp => "method.icmp",
            Self::UdpEcho => "method.udp_echo",
            Self::TcpConnect => "method.tcp_connect",
        }
    }
}

pub fn run_placeholder() -> Result<(), CoreError> {
    Err(CoreError::Unsupported {
        feature: "ping_engine_stage_08".into(),
    })
}
