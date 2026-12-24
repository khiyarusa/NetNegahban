//! Versioned, privacy-scrubbed export/import schema v1 (stage 23).
//! Data only: no SSID/BSSID, IP, neighbour identifiers, device identifiers, or links.
//! Serialization stays deterministic and validation is memory-bounded.

use serde::{Deserialize, Serialize};

use crate::error::{validate, CoreError};

pub const EXPORT_SCHEMA_VERSION: u32 = 1;
pub const MAX_RECORDS: usize = 50_000;

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportSpeedRecord {
    pub id: String,
    pub timestamp_ms: u64,
    pub server_id: String,
    pub server_city: String,
    pub download_bps: u64,
    pub upload_bps: Option<u64>,
    pub samples: u32,
    pub bytes_used: u64,
    pub duration_ms: u64,
    pub confidence: String,
    pub connections_peak: u32,
    pub idle_ping_us: Option<u64>,
    pub loaded_down_us: Option<u64>,
    pub loaded_up_us: Option<u64>,
    pub grade: Option<String>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportUsageDay {
    pub epoch_day: i64,
    pub mobile_bytes: u64,
    pub wifi_bytes: u64,
    pub backfilled: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportPlan {
    pub operator_id: String,
    pub volume_bytes: u64,
    pub rollover_bytes: u64,
    pub rollover_cap_bytes: u64,
    pub used_bytes: u64,
    pub manual_offset_bytes: i64,
    pub period_days: u16,
    pub elapsed_days: u16,
    pub night_start_hour: u8,
    pub night_end_hour: u8,
    pub night_volume_bytes: u64,
    pub night_used_bytes: u64,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportOutage {
    pub id: String,
    pub kind: String,
    pub start_ms: u64,
    pub end_ms: Option<u64>,
    pub inferred: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportDiagnosis {
    pub timestamp_ms: u64,
    pub healthy: bool,
    pub cause_ids: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportSettings {
    pub language: String,
    pub numerals: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ExportBundle {
    pub schema: String,
    pub version: u32,
    pub speed_tests: Vec<ExportSpeedRecord>,
    pub usage_days: Vec<ExportUsageDay>,
    pub plans: Vec<ExportPlan>,
    pub outages: Vec<ExportOutage>,
    pub diagnoses: Vec<ExportDiagnosis>,
    pub settings: ExportSettings,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct ImportCounts {
    pub speed_tests: usize,
    pub usage_days: usize,
    pub plans: usize,
    pub outages: usize,
    pub diagnoses: usize,
}

impl ExportBundle {
    #[must_use]
    pub fn empty() -> Self {
        Self {
            schema: "netnegahban.export".to_owned(),
            version: EXPORT_SCHEMA_VERSION,
            speed_tests: Vec::new(),
            usage_days: Vec::new(),
            plans: Vec::new(),
            outages: Vec::new(),
            diagnoses: Vec::new(),
            settings: ExportSettings {
                language: "system".to_owned(),
                numerals: "latin".to_owned(),
            },
        }
    }

    #[must_use]
    pub fn counts(&self) -> ImportCounts {
        ImportCounts {
            speed_tests: self.speed_tests.len(),
            usage_days: self.usage_days.len(),
            plans: self.plans.len(),
            outages: self.outages.len(),
            diagnoses: self.diagnoses.len(),
        }
    }
}

pub fn validate_export(bundle: &ExportBundle) -> Result<(), CoreError> {
    if bundle.schema != "netnegahban.export" {
        return Err(CoreError::invalid("schema", "not_netnegahban"));
    }
    if bundle.version != EXPORT_SCHEMA_VERSION {
        return Err(CoreError::invalid("version", "unsupported_newer_or_older"));
    }
    validate::bounded_len("speed_tests", &bundle.speed_tests, MAX_RECORDS)?;
    validate::bounded_len("usage_days", &bundle.usage_days, MAX_RECORDS)?;
    validate::bounded_len("plans", &bundle.plans, 32)?;
    validate::bounded_len("outages", &bundle.outages, MAX_RECORDS)?;
    validate::bounded_len("diagnoses", &bundle.diagnoses, MAX_RECORDS)?;
    validate::label("language", &bundle.settings.language)?;
    validate::label("numerals", &bundle.settings.numerals)?;
    for test in &bundle.speed_tests {
        validate::id("speed.id", &test.id)?;
        validate::id("speed.server_id", &test.server_id)?;
        validate::label("speed.server_city", &test.server_city)?;
        validate::label("speed.confidence", &test.confidence)?;
        if test.server_city.contains("://") || test.server_city.contains('@') {
            return Err(CoreError::invalid(
                "speed.server_city",
                "link_or_identifier",
            ));
        }
    }
    for day in &bundle.usage_days {
        if day.epoch_day < 0 {
            return Err(CoreError::invalid("usage.epoch_day", "negative"));
        }
    }
    for plan in &bundle.plans {
        validate::id("plan.operator_id", &plan.operator_id)?;
        if plan.period_days == 0 || plan.period_days > 400 || plan.elapsed_days > plan.period_days {
            return Err(CoreError::invalid("plan.period_days", "range"));
        }
        if plan.night_start_hour > 23 || plan.night_end_hour > 23 {
            return Err(CoreError::invalid("plan.night_hours", "range"));
        }
    }
    for outage in &bundle.outages {
        validate::id("outage.id", &outage.id)?;
        validate::id("outage.kind", &outage.kind)?;
    }
    for diagnosis in &bundle.diagnoses {
        validate::bounded_len("diagnosis.cause_ids", &diagnosis.cause_ids, 64)?;
        for cause in &diagnosis.cause_ids {
            validate::id("diagnosis.cause_id", cause)?;
        }
    }
    Ok(())
}

#[must_use]
pub fn merge_dedupe(existing: &ExportBundle, imported: ExportBundle) -> ExportBundle {
    let mut merged = existing.clone();
    for test in imported.speed_tests {
        if !merged.speed_tests.iter().any(|old| old.id == test.id) {
            merged.speed_tests.push(test);
        }
    }
    for day in imported.usage_days {
        if let Some(old) = merged
            .usage_days
            .iter_mut()
            .find(|old| old.epoch_day == day.epoch_day)
        {
            old.mobile_bytes = old.mobile_bytes.max(day.mobile_bytes);
            old.wifi_bytes = old.wifi_bytes.max(day.wifi_bytes);
            old.backfilled = old.backfilled && day.backfilled;
        } else {
            merged.usage_days.push(day);
        }
    }
    for outage in imported.outages {
        if !merged.outages.iter().any(|old| {
            old.id == outage.id || (old.kind == outage.kind && old.start_ms == outage.start_ms)
        }) {
            merged.outages.push(outage);
        }
    }
    for diagnosis in imported.diagnoses {
        if !merged.diagnoses.iter().any(|old| {
            old.timestamp_ms == diagnosis.timestamp_ms && old.cause_ids == diagnosis.cause_ids
        }) {
            merged.diagnoses.push(diagnosis);
        }
    }
    if !imported.plans.is_empty() {
        merged.plans = imported.plans;
    }
    merged.settings = imported.settings;
    merged.speed_tests.sort_by(|a, b| a.id.cmp(&b.id));
    merged.usage_days.sort_by_key(|day| day.epoch_day);
    merged
        .outages
        .sort_by(|a, b| (a.start_ms, &a.id).cmp(&(b.start_ms, &b.id)));
    merged
        .diagnoses
        .sort_by(|a, b| (a.timestamp_ms, &a.cause_ids).cmp(&(b.timestamp_ms, &b.cause_ids)));
    merged
}

/// Parse with a hard byte cap before serde allocation; no partial bundle is returned on error.
pub fn parse_import(bytes: &[u8]) -> Result<ExportBundle, CoreError> {
    if bytes.len() > validate::MAX_IMPORT_BYTES {
        return Err(CoreError::ImportTooLarge);
    }
    if bytes.is_empty() {
        return Err(CoreError::ImportCorrupt);
    }
    let value: serde_json::Value =
        serde_json::from_slice(bytes).map_err(|_| CoreError::ImportCorrupt)?;
    let obj = value.as_object().ok_or(CoreError::ImportNotBundle)?;
    if obj.get("schema").and_then(|v| v.as_str()) != Some("netnegahban.export") {
        return Err(CoreError::ImportNotBundle);
    }
    let version = obj
        .get("version")
        .and_then(|v| v.as_u64())
        .ok_or(CoreError::ImportNotBundle)?;
    if version > u64::from(EXPORT_SCHEMA_VERSION) {
        return Err(CoreError::ImportNewerVersion);
    }
    if version != u64::from(EXPORT_SCHEMA_VERSION) {
        return Err(CoreError::ImportCorrupt);
    }
    let bundle: ExportBundle =
        serde_json::from_value(value).map_err(|_| CoreError::ImportCorrupt)?;
    validate_export(&bundle).map_err(|_| CoreError::ImportCorrupt)?;
    Ok(bundle)
}

pub fn serialize_export(bundle: &ExportBundle) -> Result<Vec<u8>, CoreError> {
    validate_export(bundle)?;
    serde_json::to_vec(bundle).map_err(|_| CoreError::internal("export.serialize"))
}

/// RFC4180-style CSV escaping; Persian text and commas stay in one cell.
#[must_use]
pub fn csv_cell(value: &str) -> String {
    let formula_prefix = value
        .chars()
        .next()
        .is_some_and(|c| matches!(c, '=' | '+' | '-' | '@'));
    let safe = if formula_prefix {
        format!("'{value}")
    } else {
        value.to_owned()
    };
    if formula_prefix || safe.contains([',', '"', '\n', '\r']) {
        format!("\"{}\"", safe.replace('"', "\"\""))
    } else {
        safe
    }
}

#[must_use]
pub fn speed_csv(records: &[ExportSpeedRecord]) -> String {
    let mut out = String::from("id,timestamp_ms,server_id,server_city,download_bps,upload_bps,samples,bytes_used,duration_ms,confidence\n");
    for r in records {
        out.push_str(&format!(
            "{},{},{},{},{},{},{},{},{},{}\n",
            csv_cell(&r.id),
            r.timestamp_ms,
            csv_cell(&r.server_id),
            csv_cell(&r.server_city),
            r.download_bps,
            r.upload_bps.map_or(String::new(), |v| v.to_string()),
            r.samples,
            r.bytes_used,
            r.duration_ms,
            csv_cell(&r.confidence),
        ));
    }
    out
}

#[must_use]
pub fn usage_csv(records: &[ExportUsageDay]) -> String {
    let mut out = String::from("epoch_day,mobile_bytes,wifi_bytes,backfilled\n");
    for r in records {
        out.push_str(&format!(
            "{},{},{},{}\n",
            r.epoch_day,
            r.mobile_bytes,
            r.wifi_bytes,
            u8::from(r.backfilled),
        ));
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    fn sample() -> ExportBundle {
        let mut b = ExportBundle::empty();
        b.speed_tests.push(ExportSpeedRecord {
            id: "one".into(),
            timestamp_ms: 100,
            server_id: "cloudflare".into(),
            server_city: "تهران، ایران".into(),
            download_bps: 42_000_000,
            upload_bps: Some(5_000_000),
            samples: 18,
            bytes_used: 5_000_000,
            duration_ms: 10_000,
            confidence: "HIGH".into(),
            connections_peak: 4,
            idle_ping_us: Some(24_000),
            loaded_down_us: Some(30_000),
            loaded_up_us: None,
            grade: Some("A".into()),
        });
        b.usage_days.push(ExportUsageDay {
            epoch_day: 20_000,
            mobile_bytes: 100,
            wifi_bytes: 200,
            backfilled: false,
        });
        b
    }

    #[test]
    fn round_trip_dedupe_and_csv_escaping() {
        let b = sample();
        let bytes = serialize_export(&b).unwrap();
        assert_eq!(parse_import(&bytes).unwrap(), b);
        let merged = merge_dedupe(&b, b.clone());
        assert_eq!(merged.speed_tests.len(), 1);
        assert_eq!(merged.usage_days.len(), 1);
        assert!(speed_csv(&b.speed_tests).contains("تهران، ایران"));
        assert!(usage_csv(&b.usage_days).contains("20000,100,200,0"));
        let text = String::from_utf8(bytes).unwrap();
        assert!(!text.contains("ssid"));
        assert!(!text.contains("bssid"));
        assert!(!text.contains("ip_address"));
    }

    #[test]
    fn malformed_schema_and_bounds_are_rejected() {
        assert!(parse_import(b"").is_err());
        assert!(parse_import(b"not-json").is_err());
        assert!(parse_import(br#"{"schema":"other","version":1}"#).is_err());
        let mut b = sample();
        b.version = 2;
        let bytes = serde_json::to_vec(&b).unwrap();
        assert_eq!(
            parse_import(&bytes).unwrap_err(),
            CoreError::ImportNewerVersion
        );
    }

    #[test]
    fn import_error_codes_are_distinct_and_merge_updates_plan_settings() {
        assert_eq!(
            parse_import(b"not json").unwrap_err(),
            CoreError::ImportCorrupt
        );
        assert_eq!(
            parse_import(br#"{"schema":"other","version":1}"#).unwrap_err(),
            CoreError::ImportNotBundle
        );
        let mut newer = ExportBundle::empty();
        newer.version = 2;
        assert_eq!(
            parse_import(&serde_json::to_vec(&newer).unwrap()).unwrap_err(),
            CoreError::ImportNewerVersion
        );
        assert_eq!(
            parse_import(&vec![b' '; validate::MAX_IMPORT_BYTES + 1]).unwrap_err(),
            CoreError::ImportTooLarge
        );
        let mut a = sample();
        a.settings.language = "persian".into();
        let mut b = sample();
        b.speed_tests[0].download_bps = 99;
        b.usage_days[0].mobile_bytes = 500;
        b.settings.numerals = "persian".into();
        b.plans.push(ExportPlan {
            operator_id: "irancell".into(),
            volume_bytes: 10_000_000_000,
            rollover_bytes: 0,
            rollover_cap_bytes: 0,
            used_bytes: 1_000,
            manual_offset_bytes: 0,
            period_days: 30,
            elapsed_days: 2,
            night_start_hour: 2,
            night_end_hour: 8,
            night_volume_bytes: 0,
            night_used_bytes: 0,
        });
        let merged = merge_dedupe(&a, b);
        assert_eq!(merged.speed_tests.len(), 1);
        assert_eq!(merged.usage_days.len(), 1);
        assert_eq!(merged.usage_days[0].mobile_bytes, 500);
        assert_eq!(merged.plans.len(), 1);
        assert_eq!(merged.settings.numerals, "persian");
    }

    #[test]
    fn malicious_import_shapes_are_bounded_and_rejected() {
        // Deep nesting must be rejected without stack overflow.
        let deep = format!("{}1{}", "[".repeat(2000), "]".repeat(2000));
        assert_eq!(
            parse_import(deep.as_bytes()).unwrap_err(),
            CoreError::ImportCorrupt
        );
        // Huge integers and wrong types are rejected.
        let huge = br#"{"schema":"netnegahban.export","version":1,"speed_tests":[],"usage_days":[{"epoch_day":999999999999999999999999999999,"mobile_bytes":0,"wifi_bytes":0,"backfilled":false}],"plans":[],"outages":[],"diagnoses":[],"settings":{"language":"fa","numerals":"latin"}}"#;
        assert_eq!(parse_import(huge).unwrap_err(), CoreError::ImportCorrupt);
        let wrong_type = br#"{"schema":"netnegahban.export","version":1,"speed_tests":"many","usage_days":[],"plans":[],"outages":[],"diagnoses":[],"settings":{"language":"fa","numerals":"latin"}}"#;
        assert_eq!(
            parse_import(wrong_type).unwrap_err(),
            CoreError::ImportCorrupt
        );
        // Record-count cap is enforced before merging/storing.
        let mut oversized = ExportBundle::empty();
        let template = sample().speed_tests.remove(0);
        oversized.speed_tests = vec![template; MAX_RECORDS + 1];
        assert_eq!(
            validate_export(&oversized).unwrap_err(),
            CoreError::invalid("speed_tests", "too_many_items")
        );
        // Oversized arrays in JSON stay under the byte cap or are rejected.
        let mut huge_array =
            String::from(r#"{"schema":"netnegahban.export","version":1,"speed_tests":["#);
        for i in 0..=MAX_RECORDS {
            if i > 0 {
                huge_array.push(',');
            }
            huge_array.push_str("{}");
        }
        huge_array.push_str(r#"],"usage_days":[],"plans":[],"outages":[],"diagnoses":[],"settings":{"language":"fa","numerals":"latin"}}"#);
        assert!(parse_import(huge_array.as_bytes()).is_err());
        // Valid Persian labels remain accepted.
        let bundle = sample();
        assert!(validate_export(&bundle).is_ok());
    }

    #[test]
    fn csv_formula_cells_are_quoted_with_apostrophe() {
        assert_eq!(csv_cell("=cmd()"), "\"'=cmd()\"");
        assert_eq!(csv_cell("a,b"), "\"a,b\"");
    }

    proptest! {
        #[test]
        fn arbitrary_bytes_never_panic(bytes in proptest::collection::vec(any::<u8>(), 0..1024)) {
            let _ = parse_import(&bytes);
        }

        #[test]
        fn csv_does_not_break_rows(city in "[^\\x00-\\x1f]{0,40}") {
            let cell = csv_cell(&city);
            let b = ExportSpeedRecord {
                id: "id".into(), timestamp_ms: 0, server_id: "s".into(), server_city: city,
                download_bps: 0, upload_bps: None, samples: 0, bytes_used: 0,
                duration_ms: 0, confidence: "LOW".into(), connections_peak: 0,
                idle_ping_us: None, loaded_down_us: None, loaded_up_us: None, grade: None,
            };
            let csv = speed_csv(&[b]);
            prop_assert!(csv.ends_with('\n'));
            prop_assert!(csv.contains(&cell));
        }
    }
}
