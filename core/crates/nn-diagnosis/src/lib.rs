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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn healthy_report_is_first_class() {
        let r = DiagnosisReport::healthy(42);
        assert!(r.healthy);
        assert!(r.causes.is_empty());
    }
}
