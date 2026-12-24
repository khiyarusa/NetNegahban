#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-diagnosis` — explainable rule engine (rules v1 arrive in stage 17).
//! Returns stable cause/evidence/fix ids; Kotlin owns all fa/en/ru wording.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ConfidenceLevel {
    High,
    Medium,
    Low,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct EvidenceItem {
    pub code: String,
    pub value: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Cause {
    pub cause_id: String,
    pub confidence: ConfidenceLevel,
    pub evidence: Vec<EvidenceItem>,
    pub fix_step_ids: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DiagnosisReport {
    pub at_ms: i64,
    pub causes: Vec<Cause>,
    pub healthy: bool,
}

impl DiagnosisReport {
    #[must_use]
    pub fn healthy(at_ms: i64) -> Self {
        Self {
            at_ms,
            causes: Vec::new(),
            healthy: true,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum TransportKind {
    Wifi,
    Mobile,
    Ethernet,
    None,
    Unknown,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DiagnosisInput {
    pub transport: TransportKind,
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
    pub packet_loss_bp: Option<u16>,
    pub background_consumer: Option<String>,
    pub busy_hour: bool,
}

impl Default for DiagnosisInput {
    fn default() -> Self {
        Self {
            transport: TransportKind::Unknown,
            validated: true,
            captive_portal: false,
            vpn: false,
            roaming: false,
            data_saver: false,
            signal_poor: false,
            wifi_congested: false,
            dns_failing: false,
            dns_slow: false,
            ping_high_us: None,
            jitter_high: false,
            packet_loss_bp: None,
            background_consumer: None,
            busy_hour: false,
        }
    }
}

fn cause(
    id: &str,
    confidence: ConfidenceLevel,
    score: u8,
    evidence: Vec<(&str, String)>,
    fixes: &[&str],
) -> (u8, Cause) {
    (
        score,
        Cause {
            cause_id: id.to_owned(),
            confidence,
            evidence: evidence
                .into_iter()
                .map(|(code, value)| EvidenceItem {
                    code: code.to_owned(),
                    value,
                })
                .collect(),
            fix_step_ids: fixes.iter().map(|s| (*s).to_owned()).collect(),
        },
    )
}

/// Rule-based explainable diagnosis; returns ranked causes with evidence and fix ids.
#[must_use]
pub fn diagnose(input: &DiagnosisInput, at_ms: i64) -> DiagnosisReport {
    let mut ranked: Vec<(u8, Cause)> = Vec::new();
    if input.captive_portal {
        ranked.push(cause(
            "captive_portal",
            ConfidenceLevel::High,
            98,
            vec![("captive_portal", "true".into())],
            &["open_captive_login", "retry_test"],
        ));
    }
    if input.transport == TransportKind::None {
        ranked.push(cause(
            "no_connection",
            ConfidenceLevel::High,
            97,
            vec![("transport", "none".into())],
            &["turn_on_data_or_wifi", "check_airplane"],
        ));
    } else if !input.validated {
        ranked.push(cause(
            "internet_unvalidated",
            ConfidenceLevel::High,
            90,
            vec![("validated", "false".into())],
            &["check_router_internet", "retry_test"],
        ));
    }
    if input.packet_loss_bp.is_some_and(|bp| bp >= 200) {
        ranked.push(cause(
            "packet_loss",
            ConfidenceLevel::High,
            86,
            vec![(
                "packet_loss_bp",
                input.packet_loss_bp.unwrap_or(0).to_string(),
            )],
            &["check_wifi_signal", "move_closer_to_router", "retry_test"],
        ));
    }
    if input.signal_poor {
        ranked.push(cause(
            "weak_signal",
            ConfidenceLevel::High,
            82,
            vec![("signal", "poor".into())],
            &["walk_test", "move_closer_to_router", "try_5ghz_or_band"],
        ));
    }
    if input.dns_failing || input.dns_slow {
        let score = if input.dns_failing { 80 } else { 66 };
        ranked.push(cause(
            "dns_problem",
            if input.dns_failing {
                ConfidenceLevel::High
            } else {
                ConfidenceLevel::Medium
            },
            score,
            vec![(
                "dns",
                if input.dns_failing {
                    "failing".into()
                } else {
                    "slow".into()
                },
            )],
            &["compare_resolvers", "private_dns_guidance"],
        ));
    }
    if input.wifi_congested {
        ranked.push(cause(
            "wifi_congestion",
            ConfidenceLevel::Medium,
            76,
            vec![("wifi", "congested".into())],
            &["change_wifi_channel", "try_5ghz"],
        ));
    }
    if input.jitter_high || input.ping_high_us.is_some_and(|us| us >= 120_000) {
        ranked.push(cause(
            "high_latency",
            ConfidenceLevel::Medium,
            74,
            vec![("latency", "high".into())],
            &["check_background_apps", "retry_test", "try_5ghz"],
        ));
    }
    if input.vpn {
        ranked.push(cause(
            "vpn_active",
            ConfidenceLevel::Medium,
            70,
            vec![("vpn", "true".into())],
            &["compare_without_vpn"],
        ));
    }
    if let Some(app) = &input.background_consumer {
        if !app.is_empty() {
            ranked.push(cause(
                "background_usage",
                ConfidenceLevel::Medium,
                64,
                vec![("background_app", app.clone())],
                &["restrict_background_app"],
            ));
        }
    }
    if input.busy_hour {
        ranked.push(cause(
            "busy_hour",
            ConfidenceLevel::Low,
            56,
            vec![("time_of_day", "busy".into())],
            &["retry_later", "try_5ghz"],
        ));
    }
    if input.roaming {
        ranked.push(cause(
            "roaming",
            ConfidenceLevel::Low,
            52,
            vec![("roaming", "true".into())],
            &["check_roaming_tariff"],
        ));
    }
    if input.data_saver {
        ranked.push(cause(
            "data_saver",
            ConfidenceLevel::Low,
            48,
            vec![("data_saver", "true".into())],
            &["check_data_saver"],
        ));
    }
    ranked.sort_by(|a, b| b.0.cmp(&a.0).then_with(|| a.1.cause_id.cmp(&b.1.cause_id)));
    let causes: Vec<Cause> = ranked.into_iter().take(5).map(|(_, c)| c).collect();
    DiagnosisReport {
        at_ms,
        healthy: causes.is_empty(),
        causes,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn healthy_report_is_first_class() {
        let r = DiagnosisReport::healthy(42);
        assert!(r.healthy);
        assert!(r.causes.is_empty());
        assert!(diagnose(&DiagnosisInput::default(), 1).healthy);
    }

    #[test]
    fn ranked_causes_with_evidence_and_fixes() {
        let input = DiagnosisInput {
            transport: TransportKind::Wifi,
            validated: true,
            wifi_congested: true,
            signal_poor: true,
            dns_slow: true,
            packet_loss_bp: Some(350),
            ..DiagnosisInput::default()
        };
        let report = diagnose(&input, 5);
        assert!(!report.healthy);
        assert_eq!(report.causes[0].cause_id, "packet_loss");
        assert!(report
            .causes
            .iter()
            .any(|c| c.cause_id == "wifi_congestion"));
        assert!(report.causes.iter().any(|c| c.cause_id == "dns_problem"));
        assert!(!report.causes[0].fix_step_ids.is_empty());
        assert!(!report.causes[0].evidence.is_empty());
    }

    #[test]
    fn captive_and_offline_rank_highest() {
        let captive = DiagnosisInput {
            captive_portal: true,
            ..DiagnosisInput::default()
        };
        assert_eq!(diagnose(&captive, 1).causes[0].cause_id, "captive_portal");
        let offline = DiagnosisInput {
            transport: TransportKind::None,
            ..DiagnosisInput::default()
        };
        let r = diagnose(&offline, 1);
        assert_eq!(r.causes[0].cause_id, "no_connection");
        assert!(r.causes.len() <= 5);
    }
}
