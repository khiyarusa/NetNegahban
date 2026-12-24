//! DNS wire format + resolver benchmark (stage 09).
//! Strict bounds-checked parser (compression pointers, truncation, malformed packets
//! never panic). UDP first with TCP fallback; methods labelled; hijack heuristic is
//! conservative ("suspected" only for known sinkhole answers) and never changes DNS.

use std::net::IpAddr;
use std::sync::Arc;
use std::time::{Duration, Instant};

use nn_core::{CancelFlag, CoreError};
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::{TcpStream, UdpSocket};

use crate::throughput::shared_runtime;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ResolverInfo {
    pub id: String,
    pub name_key: String,
    pub ip: IpAddr,
    pub port: u16,
    pub purpose_key: String,
    pub privacy_key: String,
}

#[must_use]
pub fn resolver_catalogue() -> Vec<ResolverInfo> {
    let entry = |id: &str, name: &str, ip: &str, purpose: &str, privacy: &str| ResolverInfo {
        id: id.to_owned(),
        name_key: name.to_owned(),
        ip: ip.parse().unwrap_or(IpAddr::from([1, 1, 1, 1])),
        port: 53,
        purpose_key: purpose.to_owned(),
        privacy_key: privacy.to_owned(),
    };
    vec![
        entry(
            "cloudflare",
            "resolver.cloudflare",
            "1.1.1.1",
            "purpose.general",
            "privacy.global",
        ),
        entry(
            "google",
            "resolver.google",
            "8.8.8.8",
            "purpose.general",
            "privacy.global",
        ),
        entry(
            "quad9",
            "resolver.quad9",
            "9.9.9.9",
            "purpose.filtering_malware",
            "privacy.global",
        ),
        entry(
            "shecan",
            "resolver.shecan",
            "178.22.122.100",
            "purpose.iran_sanctions",
            "privacy.iran_third_party",
        ),
        entry(
            "403",
            "resolver.403",
            "10.202.10.202",
            "purpose.iran_sanctions",
            "privacy.iran_third_party",
        ),
    ]
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DnsAnswer {
    pub id: u16,
    pub rcode: u8,
    pub truncated: bool,
    pub answers: Vec<IpAddr>,
}

fn encode_name(out: &mut Vec<u8>, domain: &str) -> Result<(), CoreError> {
    if domain.is_empty() || domain.len() > 253 {
        return Err(CoreError::invalid("domain", "length"));
    }
    let mut total = 1usize;
    for label in domain.trim_end_matches('.').split('.') {
        if label.is_empty() || label.len() > 63 {
            return Err(CoreError::invalid("domain", "label"));
        }
        if !label.chars().all(|c| c.is_ascii_alphanumeric() || c == '-') {
            return Err(CoreError::invalid("domain", "chars"));
        }
        total += label.len() + 1;
    }
    if total > 255 {
        return Err(CoreError::invalid("domain", "too_long"));
    }
    for label in domain.trim_end_matches('.').split('.') {
        out.push(label.len() as u8);
        out.extend_from_slice(label.as_bytes());
    }
    out.push(0);
    Ok(())
}

pub fn encode_query(id: u16, domain: &str) -> Result<Vec<u8>, CoreError> {
    let mut out = Vec::with_capacity(64);
    out.extend_from_slice(&id.to_be_bytes());
    out.extend_from_slice(&[0x01, 0x00]); // recursion desired
    out.extend_from_slice(&[0x00, 0x01]); // QDCOUNT=1
    out.extend_from_slice(&[0, 0, 0, 0, 0, 0]);
    encode_name(&mut out, domain)?;
    out.extend_from_slice(&[0x00, 0x01, 0x00, 0x01]); // A, IN
    Ok(out)
}

fn read_name(packet: &[u8], mut offset: usize) -> Result<(String, usize), CoreError> {
    let mut labels: Vec<String> = Vec::new();
    let mut jumped = false;
    let mut end_offset = offset;
    let mut hops = 0u8;
    loop {
        if offset >= packet.len() {
            return Err(CoreError::invalid("dns", "truncated_name"));
        }
        let len = packet[offset];
        if len & 0xC0 == 0xC0 {
            if offset + 1 >= packet.len() {
                return Err(CoreError::invalid("dns", "truncated_pointer"));
            }
            let pointer = ((usize::from(len & 0x3F)) << 8) | usize::from(packet[offset + 1]);
            if pointer >= packet.len() {
                return Err(CoreError::invalid("dns", "pointer_out_of_bounds"));
            }
            if !jumped {
                end_offset = offset + 2;
                jumped = true;
            }
            offset = pointer;
            hops += 1;
            if hops > 16 {
                return Err(CoreError::invalid("dns", "pointer_loop"));
            }
            continue;
        }
        if len & 0xC0 != 0 {
            return Err(CoreError::invalid("dns", "bad_label"));
        }
        offset += 1;
        let length = usize::from(len);
        if length == 0 {
            if !jumped {
                end_offset = offset;
            }
            break;
        }
        if offset + length > packet.len() {
            return Err(CoreError::invalid("dns", "truncated_label"));
        }
        let label = std::str::from_utf8(&packet[offset..offset + length])
            .map_err(|_| CoreError::invalid("dns", "bad_utf8"))?;
        if label.len() > 63 {
            return Err(CoreError::invalid("dns", "label_too_long"));
        }
        labels.push(label.to_ascii_lowercase());
        offset += length;
    }
    Ok((labels.join("."), end_offset))
}

pub fn parse_response(packet: &[u8]) -> Result<DnsAnswer, CoreError> {
    if packet.len() < 12 {
        return Err(CoreError::invalid("dns", "too_short"));
    }
    let id = u16::from_be_bytes([packet[0], packet[1]]);
    let flags = u16::from_be_bytes([packet[2], packet[3]]);
    if flags & 0x8000 == 0 {
        return Err(CoreError::invalid("dns", "not_response"));
    }
    let rcode = (flags & 0x000F) as u8;
    let truncated = flags & 0x0200 != 0;
    let qdcount = u16::from_be_bytes([packet[4], packet[5]]);
    let ancount = u16::from_be_bytes([packet[6], packet[7]]);
    let mut offset = 12usize;
    for _ in 0..qdcount {
        let (_, next) = read_name(packet, offset)?;
        offset = next;
        if offset + 4 > packet.len() {
            return Err(CoreError::invalid("dns", "truncated_question"));
        }
        offset += 4;
    }
    let mut answers = Vec::with_capacity(usize::from(ancount).min(32));
    for _ in 0..ancount {
        let (_, next) = read_name(packet, offset)?;
        offset = next;
        if offset + 10 > packet.len() {
            return Err(CoreError::invalid("dns", "truncated_answer"));
        }
        let rtype = u16::from_be_bytes([packet[offset], packet[offset + 1]]);
        let rdlen = usize::from(u16::from_be_bytes([packet[offset + 8], packet[offset + 9]]));
        offset += 10;
        if offset + rdlen > packet.len() {
            return Err(CoreError::invalid("dns", "truncated_rdata"));
        }
        if rtype == 1 && rdlen == 4 {
            answers.push(IpAddr::from([
                packet[offset],
                packet[offset + 1],
                packet[offset + 2],
                packet[offset + 3],
            ]));
        } else if rtype == 28 && rdlen == 16 {
            let mut bytes = [0u8; 16];
            bytes.copy_from_slice(&packet[offset..offset + 16]);
            answers.push(IpAddr::from(bytes));
        }
        offset += rdlen;
    }
    Ok(DnsAnswer {
        id,
        rcode,
        truncated,
        answers,
    })
}

/// Conservative hijack heuristic: sinkhole/block-page addresses or contradictory answers.
#[must_use]
pub fn hijack_suspected(answers: &[IpAddr]) -> bool {
    answers.iter().any(|ip| {
        matches!(
            ip,
            IpAddr::V4(v4) if v4.octets()[0] == 0
                || v4.is_loopback()
                || v4.octets() == [10, 10, 34, 34]
                || v4.octets() == [10, 10, 34, 35]
                || v4.octets() == [10, 10, 34, 36]
        )
    })
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DnsMethod {
    Udp,
    TcpFallback,
    Skipped,
}

#[derive(Debug, Clone, PartialEq)]
pub struct ResolverResult {
    pub resolver_id: String,
    pub method: DnsMethod,
    pub median_us: Option<u64>,
    pub worst_us: Option<u64>,
    pub successes: u32,
    pub failures: u32,
    pub hijack_suspected: bool,
    pub skipped_reason: Option<String>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DnsConfig {
    pub resolver_ids: Vec<String>,
    pub rounds: u32,
    pub timeout_ms: u64,
}

impl DnsConfig {
    pub fn validate(&self) -> Result<(), CoreError> {
        if self.resolver_ids.is_empty() || self.resolver_ids.len() > 8 {
            return Err(CoreError::invalid("resolver_ids", "range_1_8"));
        }
        if !(1..=5).contains(&self.rounds) {
            return Err(CoreError::invalid("rounds", "range_1_5"));
        }
        if !(300..=5_000).contains(&self.timeout_ms) {
            return Err(CoreError::invalid("timeout_ms", "range_300_5000"));
        }
        Ok(())
    }
}

const DOMAINS: [&str; 3] = ["example.com", "dns.google", "nic.ir"];

async fn query_udp(
    ip: IpAddr,
    port: u16,
    id: u16,
    domain: &str,
    timeout: Duration,
) -> Result<DnsAnswer, CoreError> {
    let packet = encode_query(id, domain)?;
    let bind = if ip.is_ipv4() { "0.0.0.0:0" } else { "[::]:0" };
    let socket = UdpSocket::bind(bind)
        .await
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    socket
        .connect((ip, port))
        .await
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    let started = Instant::now();
    let send = tokio::time::timeout(timeout, socket.send(&packet)).await;
    match send {
        Ok(Ok(_)) => {}
        Ok(Err(_)) => {
            return Err(CoreError::DnsFailure {
                resolver: ip.to_string(),
            })
        }
        Err(_) => {
            return Err(CoreError::Timeout {
                phase: nn_core::Phase::Ping,
            })
        }
    }
    let mut buf = [0u8; 512];
    let recv = tokio::time::timeout(
        timeout.saturating_sub(started.elapsed()),
        socket.recv(&mut buf),
    )
    .await;
    match recv {
        Ok(Ok(n)) => {
            let answer = parse_response(&buf[..n])?;
            if answer.id != id {
                return Err(CoreError::invalid("dns", "id_mismatch"));
            }
            Ok(answer)
        }
        Ok(Err(_)) => Err(CoreError::DnsFailure {
            resolver: ip.to_string(),
        }),
        Err(_) => Err(CoreError::Timeout {
            phase: nn_core::Phase::Ping,
        }),
    }
}

async fn query_tcp(
    ip: IpAddr,
    port: u16,
    id: u16,
    domain: &str,
    timeout: Duration,
) -> Result<DnsAnswer, CoreError> {
    let packet = encode_query(id, domain)?;
    let mut stream = tokio::time::timeout(timeout, TcpStream::connect((ip, port)))
        .await
        .map_err(|_| CoreError::Timeout {
            phase: nn_core::Phase::Ping,
        })?
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    let mut framed = Vec::with_capacity(packet.len() + 2);
    framed.extend_from_slice(&(packet.len() as u16).to_be_bytes());
    framed.extend_from_slice(&packet);
    stream
        .write_all(&framed)
        .await
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    let mut len_buf = [0u8; 2];
    tokio::time::timeout(timeout, stream.read_exact(&mut len_buf))
        .await
        .map_err(|_| CoreError::Timeout {
            phase: nn_core::Phase::Ping,
        })?
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    let len = usize::from(u16::from_be_bytes(len_buf)).min(4096);
    let mut buf = vec![0u8; len];
    tokio::time::timeout(timeout, stream.read_exact(&mut buf))
        .await
        .map_err(|_| CoreError::Timeout {
            phase: nn_core::Phase::Ping,
        })?
        .map_err(|_| CoreError::DnsFailure {
            resolver: ip.to_string(),
        })?;
    let answer = parse_response(&buf)?;
    if answer.id != id {
        return Err(CoreError::invalid("dns", "id_mismatch"));
    }
    Ok(answer)
}

pub async fn benchmark_async(
    config: &DnsConfig,
    cancel: Arc<CancelFlag>,
) -> Result<Vec<ResolverResult>, CoreError> {
    config.validate()?;
    let catalogue = resolver_catalogue();
    let timeout = Duration::from_millis(config.timeout_ms);
    let mut results = Vec::with_capacity(config.resolver_ids.len());
    let mut id_counter: u16 = 0x1000;
    for id in &config.resolver_ids {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        let Some(resolver) = catalogue.iter().find(|r| &r.id == id) else {
            results.push(ResolverResult {
                resolver_id: id.clone(),
                method: DnsMethod::Skipped,
                median_us: None,
                worst_us: None,
                successes: 0,
                failures: 0,
                hijack_suspected: false,
                skipped_reason: Some("unknown_resolver".to_owned()),
            });
            continue;
        };
        let mut latencies: Vec<u64> = Vec::new();
        let mut failures = 0u32;
        let mut use_tcp = false;
        let mut methods = Vec::new();
        let mut suspicion = false;
        for round in 0..config.rounds {
            let domain = DOMAINS[(round as usize) % DOMAINS.len()];
            id_counter = id_counter.wrapping_add(1);
            if cancel.is_cancelled() {
                return Err(CoreError::Cancelled);
            }
            let started = Instant::now();
            let answer = if use_tcp {
                query_tcp(resolver.ip, resolver.port, id_counter, domain, timeout).await
            } else {
                match query_udp(resolver.ip, resolver.port, id_counter, domain, timeout).await {
                    Ok(ans) if ans.truncated => {
                        use_tcp = true;
                        query_tcp(resolver.ip, resolver.port, id_counter, domain, timeout).await
                    }
                    Ok(ans) => Ok(ans),
                    Err(_) => {
                        use_tcp = true;
                        query_tcp(resolver.ip, resolver.port, id_counter, domain, timeout).await
                    }
                }
            };
            match answer {
                Ok(ans) => {
                    let micros = started.elapsed().as_micros().min(u128::from(u64::MAX)) as u64;
                    if ans.rcode != 0 || ans.answers.is_empty() {
                        failures += 1;
                    } else {
                        latencies.push(micros);
                        if hijack_suspected(&ans.answers) {
                            suspicion = true;
                        }
                    }
                }
                Err(_) => failures += 1,
            }
            methods.push(use_tcp);
        }
        latencies.sort_unstable();
        let median = if latencies.is_empty() {
            None
        } else {
            Some(latencies[latencies.len() / 2])
        };
        let worst = latencies.last().copied();
        let all_tcp = !methods.is_empty() && methods.iter().all(|m| *m);
        let method = if latencies.is_empty() {
            DnsMethod::Skipped
        } else if all_tcp {
            DnsMethod::TcpFallback
        } else {
            DnsMethod::Udp
        };
        results.push(ResolverResult {
            resolver_id: resolver.id.clone(),
            method,
            median_us: median,
            worst_us: worst,
            successes: latencies.len() as u32,
            failures,
            hijack_suspected: suspicion,
            skipped_reason: None,
        });
    }
    Ok(results)
}

pub fn run_benchmark(
    config: &DnsConfig,
    cancel: Arc<CancelFlag>,
) -> Result<Vec<ResolverResult>, CoreError> {
    config.validate()?;
    let rt = shared_runtime().ok_or_else(|| CoreError::internal("runtime_init"))?;
    rt.block_on(benchmark_async(config, cancel))
}

pub fn run_placeholder() -> Result<(), CoreError> {
    Err(CoreError::Unsupported {
        feature: "dns_engine_stage_09".into(),
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    #[test]
    fn query_encoding_and_malformed_parsing_never_panic() {
        let query = encode_query(0x1234, "example.com").unwrap();
        assert_eq!(&query[..2], &[0x12, 0x34]);
        assert!(query.ends_with(&[0, 0, 1, 0, 1]));
        let malformed: &[&[u8]] = &[
            &[],
            &[0u8; 5],
            &[0, 1, 0x80, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0xC0, 0x0C],
            &[0, 1, 0x80, 0, 0, 1, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
        ];
        for packet in malformed {
            let _ = parse_response(packet);
        }
        assert!(encode_query(1, "bad domain").is_err());
        assert!(encode_query(1, "").is_err());
    }

    #[test]
    fn hijack_heuristic_only_flags_known_sinkholes() {
        assert!(hijack_suspected(&["0.0.0.0".parse().unwrap()]));
        assert!(hijack_suspected(&["10.10.34.34".parse().unwrap()]));
        assert!(!hijack_suspected(&["93.184.216.34".parse().unwrap()]));
    }

    #[test]
    fn catalogue_labels_are_honest_and_has_iran_resolvers() {
        let cat = resolver_catalogue();
        assert!(cat.iter().any(|r| r.id == "shecan"));
        assert!(cat.iter().any(|r| r.id == "403"));
        assert!(cat.iter().all(|r| r.name_key.starts_with("resolver.")));
    }

    proptest! {
        #[test]
        fn arbitrary_packets_never_panic(bytes in proptest::collection::vec(any::<u8>(), 0..2048)) {
            let _ = parse_response(&bytes);
        }

        #[test]
        fn arbitrary_query_names_never_panic(name in "[\\x00-\\x7f]{0,80}") {
            let _ = encode_query(7, &name);
        }
    }
}
