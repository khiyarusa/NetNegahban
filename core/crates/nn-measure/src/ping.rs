//! Ping / jitter / packet-loss engine (stage 08).
//!
//! Methods: UDP echo/DNS-style probe preferred (labelled), TCP-connect fallback
//! (labelled). ICMP is not claimed because Android denies raw sockets without root;
//! callers requesting ICMP get a typed Unsupported error.
//! Rate caps: interval >= 200 ms, count <= 120, timeout 200..5000 ms, single target.

use std::sync::Arc;
use std::time::{Duration, Instant};

use nn_core::{CancelFlag, CoreError, Phase};
use nn_stats::{jitter_micros, loss_basis_points};
use tokio::net::{TcpStream, UdpSocket};

use crate::throughput::shared_runtime;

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
            Self::UdpEcho => "method.udp",
            Self::TcpConnect => "method.tcp_connect",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PingConfig {
    pub target_label: String,
    pub host: String,
    pub port: u16,
    pub count: u32,
    pub interval_ms: u64,
    pub timeout_ms: u64,
    /// None = auto (try UDP once, fall back to TCP), Some(true)=UDP first, Some(false)=TCP.
    pub prefer_udp: Option<bool>,
}

impl PingConfig {
    pub fn validate(&self) -> Result<(), CoreError> {
        nn_core::error::validate::host("host", &self.host)?;
        nn_core::error::validate::label("target_label", &self.target_label)?;
        if self.port == 0 {
            return Err(CoreError::invalid("port", "range_1_65535"));
        }
        if !(1..=120).contains(&self.count) {
            return Err(CoreError::invalid("count", "range_1_120"));
        }
        if !(200..=5_000).contains(&self.interval_ms) {
            return Err(CoreError::invalid("interval_ms", "range_200_5000"));
        }
        if !(200..=5_000).contains(&self.timeout_ms) {
            return Err(CoreError::invalid("timeout_ms", "range_200_5000"));
        }
        Ok(())
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PingSample {
    pub seq: u32,
    pub rtt_us: Option<u64>,
}

#[derive(Debug, Clone, PartialEq)]
pub struct PingResult {
    pub target_label: String,
    pub host: String,
    pub method: ProbeMethod,
    pub sent: u32,
    pub received: u32,
    pub loss_bp: u16,
    pub min_us: Option<u64>,
    pub p50_us: Option<u64>,
    pub p95_us: Option<u64>,
    pub max_us: Option<u64>,
    pub jitter_us: Option<f64>,
    pub samples: Vec<PingSample>,
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct PingProgress {
    pub seq: u32,
    pub total: u32,
    pub rtt_us: Option<u64>,
    pub method: ProbeMethod,
    pub received: u32,
    pub sent: u32,
}

const DNS_QUERY: [u8; 29] = [
    0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x07, b'e', b'x', b'a',
    b'm', b'p', b'l', b'e', 0x03, b'c', b'o', b'm', 0x00, 0x00, 0x01, 0x00, 0x01,
];

async fn sleep_cancel(duration: Duration, cancel: &CancelFlag) -> Result<(), CoreError> {
    let sleep = tokio::time::sleep(duration);
    tokio::pin!(sleep);
    loop {
        let poll = tokio::time::sleep(Duration::from_millis(50));
        tokio::pin!(poll);
        tokio::select! {
            () = &mut sleep => return Ok(()),
            () = &mut poll => {
                if cancel.is_cancelled() {
                    return Err(CoreError::Cancelled);
                }
            }
        }
    }
}

async fn udp_probe(
    host: &str,
    port: u16,
    timeout: Duration,
    cancel: &CancelFlag,
) -> Result<u64, CoreError> {
    if cancel.is_cancelled() {
        return Err(CoreError::Cancelled);
    }
    let socket = UdpSocket::bind("0.0.0.0:0")
        .await
        .map_err(|_| CoreError::ServerUnreachable {
            server: host.to_owned(),
        })?;
    socket
        .connect((host, port))
        .await
        .map_err(|_| CoreError::ServerUnreachable {
            server: host.to_owned(),
        })?;
    let started = Instant::now();
    let send = tokio::time::timeout(timeout, socket.send(&DNS_QUERY)).await;
    match send {
        Ok(Ok(_)) => {}
        Ok(Err(_)) => {
            return Err(CoreError::ServerUnreachable {
                server: host.to_owned(),
            })
        }
        Err(_) => return Err(CoreError::Timeout { phase: Phase::Ping }),
    }
    let mut buf = [0u8; 512];
    let recv = tokio::time::timeout(timeout, socket.recv(&mut buf)).await;
    match recv {
        Ok(Ok(n)) if n > 0 => Ok(started.elapsed().as_micros().min(u128::from(u64::MAX)) as u64),
        Ok(Ok(_)) => Err(CoreError::Timeout { phase: Phase::Ping }),
        Ok(Err(_)) => Err(CoreError::ServerUnreachable {
            server: host.to_owned(),
        }),
        Err(_) => Err(CoreError::Timeout { phase: Phase::Ping }),
    }
}

async fn tcp_probe(host: &str, port: u16, timeout: Duration) -> Result<u64, CoreError> {
    let started = Instant::now();
    let connect = tokio::time::timeout(timeout, TcpStream::connect((host, port))).await;
    match connect {
        Ok(Ok(stream)) => {
            let _ = stream.set_nodelay(true);
            Ok(started.elapsed().as_micros().min(u128::from(u64::MAX)) as u64)
        }
        Ok(Err(_)) => Err(CoreError::ServerUnreachable {
            server: host.to_owned(),
        }),
        Err(_) => Err(CoreError::Timeout { phase: Phase::Ping }),
    }
}

pub async fn ping_async<F>(
    config: &PingConfig,
    on_progress: &F,
    cancel: Arc<CancelFlag>,
) -> Result<PingResult, CoreError>
where
    F: Fn(PingProgress) + Send + Sync,
{
    config.validate()?;
    let timeout = Duration::from_millis(config.timeout_ms);
    let method = match config.prefer_udp {
        Some(true) => ProbeMethod::UdpEcho,
        Some(false) => ProbeMethod::TcpConnect,
        None => {
            let short = timeout.min(Duration::from_millis(350));
            match udp_probe(&config.host, config.port, short, &cancel).await {
                Ok(_) => ProbeMethod::UdpEcho,
                Err(CoreError::Cancelled) => return Err(CoreError::Cancelled),
                Err(_) => ProbeMethod::TcpConnect,
            }
        }
    };

    let mut samples: Vec<PingSample> = Vec::with_capacity(config.count as usize);
    let mut sent = 0u32;
    let mut received = 0u32;
    let mut rtts: Vec<Option<nn_core::Micros>> = Vec::with_capacity(config.count as usize);
    let mut raw: Vec<u64> = Vec::with_capacity(config.count as usize);

    for seq in 1..=config.count {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        sent += 1;
        let rtt = match method {
            ProbeMethod::UdpEcho => udp_probe(&config.host, config.port, timeout, &cancel).await,
            ProbeMethod::TcpConnect => tcp_probe(&config.host, config.port, timeout).await,
            ProbeMethod::Icmp => {
                return Err(CoreError::Unsupported {
                    feature: "icmp_not_permitted_on_android".to_owned(),
                })
            }
        };
        let rtt_us = match rtt {
            Ok(value) => {
                received += 1;
                raw.push(value);
                Some(value)
            }
            Err(CoreError::Cancelled) => return Err(CoreError::Cancelled),
            Err(_) => None,
        };
        samples.push(PingSample { seq, rtt_us });
        rtts.push(rtt_us.map(nn_core::Micros::new));
        let _ = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
            on_progress(PingProgress {
                seq,
                total: config.count,
                rtt_us,
                method,
                received,
                sent,
            });
        }));
        if seq < config.count {
            sleep_cancel(Duration::from_millis(config.interval_ms), &cancel).await?;
        }
    }

    raw.sort_unstable();
    let pct = |p: f64| -> Option<u64> {
        if raw.is_empty() {
            return None;
        }
        let rank = p * (raw.len() - 1) as f64;
        #[allow(clippy::cast_possible_truncation, clippy::cast_sign_loss)]
        let lo = rank.floor() as usize;
        let hi = rank.ceil().min((raw.len() - 1) as f64) as usize;
        let frac = rank - lo as f64;
        Some((raw[lo] as f64 + (raw[hi] as f64 - raw[lo] as f64) * frac).round() as u64)
    };
    Ok(PingResult {
        target_label: config.target_label.clone(),
        host: config.host.clone(),
        method,
        sent,
        received,
        loss_bp: loss_basis_points(sent - received, sent).unwrap_or(0),
        min_us: raw.first().copied(),
        p50_us: pct(0.50),
        p95_us: pct(0.95),
        max_us: raw.last().copied(),
        jitter_us: jitter_micros(&rtts),
        samples,
    })
}

/// Blocking entry for FFI facade.
pub fn run_ping<F>(
    config: &PingConfig,
    on_progress: F,
    cancel: Arc<CancelFlag>,
) -> Result<PingResult, CoreError>
where
    F: Fn(PingProgress) + Send + Sync,
{
    config.validate()?;
    let rt = shared_runtime().ok_or_else(|| CoreError::internal("runtime_init"))?;
    rt.block_on(ping_async(config, &on_progress, cancel))
}

/// Legacy placeholder kept for error-path compatibility.
pub fn run_placeholder() -> Result<(), CoreError> {
    Err(CoreError::Unsupported {
        feature: "ping_engine_stage_08".into(),
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    #[test]
    fn config_validation_caps_rate_and_inputs() {
        let base = PingConfig {
            target_label: "dns".to_owned(),
            host: "1.1.1.1".to_owned(),
            port: 53,
            count: 5,
            interval_ms: 200,
            timeout_ms: 1000,
            prefer_udp: None,
        };
        assert!(base.validate().is_ok());
        let mut fast = base.clone();
        fast.interval_ms = 50;
        assert!(fast.validate().is_err());
        let mut many = base.clone();
        many.count = 121;
        assert!(many.validate().is_err());
        let mut bad_host = base.clone();
        bad_host.host = "bad host; rm".to_owned();
        assert!(bad_host.validate().is_err());
        // LAN target and Persian label stay valid (documented single-target LAN probe).
        let lan = PingConfig {
            target_label: "شبکه محلی".to_owned(),
            host: "192.168.1.1".to_owned(),
            ..base
        };
        assert!(lan.validate().is_ok());
    }

    proptest! {
        #[test]
        fn arbitrary_hosts_and_limits_never_panic(
            host in proptest::collection::vec(any::<char>(), 0..80).prop_map(String::from_iter),
            count in 0u32..500,
            interval in 0u64..10_000,
        ) {
            let cfg = PingConfig {
                target_label: "t".to_owned(),
                host: host.clone(),
                port: 443,
                count,
                interval_ms: interval,
                timeout_ms: 1000,
                prefer_udp: None,
            };
            let outcome = cfg.validate();
            if outcome.is_ok() {
                prop_assert!(!host.is_empty() && !host.chars().any(char::is_whitespace));
                prop_assert!((1..=120).contains(&count));
                prop_assert!((200..=5_000).contains(&interval));
            }
        }
    }
}
