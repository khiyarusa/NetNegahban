#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-plan` — plan maths and exact Jalali calendar (stage 11).
//! Pure math over (plan, usage, now); never touches operator accounts, USSD or SMS.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct JalaliDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct GregorianDate {
    pub year: i32,
    pub month: u8,
    pub day: u8,
}

fn div(a: i64, b: i64) -> i64 {
    a.div_euclid(b)
}
fn modulo(a: i64, b: i64) -> i64 {
    a.rem_euclid(b)
}

/// jalaali-js compatible leap/march calculation for Solar Hijri year `jy`.
fn jal_cal(jy: i32) -> Option<(i32, i32, i32)> {
    const BREAKS: [i32; 20] = [
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324,
        2394, 2456, 3178,
    ];
    let jy64 = i64::from(jy);
    let gy = jy + 621;
    let mut leap_j = -14i64;
    let mut jp = BREAKS[0];
    let mut jump = 0i64;
    let mut found = false;
    for &jm in &BREAKS[1..] {
        jump = i64::from(jm - jp);
        if jy64 < i64::from(jm) {
            found = true;
            break;
        }
        leap_j += div(jump, 33) * 8 + div(modulo(jump, 33), 4);
        jp = jm;
    }
    if !found || jy < BREAKS[0] || jy >= BREAKS[19] {
        return None;
    }
    let mut n = jy64 - i64::from(jp);
    leap_j += div(n, 33) * 8 + div(modulo(n, 33) + 3, 4);
    if modulo(jump, 33) == 4 && jump - n == 4 {
        leap_j += 1;
    }
    let gy64 = i64::from(gy);
    let leap_g = div(gy64, 4) - div((div(gy64, 100) + 1) * 3, 4) - 150;
    let march = 20 + leap_j - leap_g;
    if jump - n < 6 {
        n = n - jump + div(jump + 4, 33) * 33;
    }
    let mut leap = ((n + 1) % 33 - 1) % 4;
    if leap == -1 {
        leap = 4;
    }
    Some((leap as i32, gy, march as i32))
}

/// Gregorian date to Julian day number (proleptic Gregorian).
#[must_use]
pub fn g2d(gy: i32, gm: u8, gd: u8) -> i64 {
    let y = i64::from(gy);
    let m = i64::from(gm);
    let d = i64::from(gd);
    let a = div(14 - m, 12);
    let y2 = y + 4800 - a;
    let m2 = m + 12 * a - 3;
    d + div(153 * m2 + 2, 5) + 365 * y2 + div(y2, 4) - div(y2, 100) + div(y2, 400) - 32045
}

/// Julian day number to Gregorian date.
#[must_use]
pub fn d2g(jdn: i64) -> GregorianDate {
    let a = jdn + 32044;
    let b = div(4 * a + 3, 146097);
    let c = a - div(146097 * b, 4);
    let d = div(4 * c + 3, 1461);
    let e = c - div(1461 * d, 4);
    let m = div(5 * e + 2, 153);
    let day = (e - div(153 * m + 2, 5) + 1) as u8;
    let month = (m + 3 - 12 * div(m, 10)) as u8;
    let year = (100 * b + d - 4800 + div(m, 10)) as i32;
    GregorianDate { year, month, day }
}

/// Jalali date to Julian day number. Returns None outside supported years 1300..=1500.
#[must_use]
pub fn j2d(jy: i32, jm: u8, jd: u8) -> Option<i64> {
    if !(1300..=1500).contains(&jy) || !(1..=12).contains(&jm) || jd == 0 {
        return None;
    }
    let max = days_in_jalali_month(jy, jm)?;
    if jd > max {
        return None;
    }
    let (_, gy, march) = jal_cal(jy)?;
    let jdn1f = g2d(gy, 3, march as u8);
    let m = i64::from(jm);
    let d = i64::from(jd);
    Some(jdn1f + (m - 1) * 31 - div(m, 7) * (m - 7) + d - 1)
}

/// Julian day number to Jalali date (supported range 1300..=1500).
#[must_use]
pub fn d2j(jdn: i64) -> Option<JalaliDate> {
    let gy = d2g(jdn).year;
    let mut jy = gy - 621;
    let (r_leap, gy2, march) = jal_cal(jy)?;
    let jdn1f = g2d(gy2, 3, march as u8);
    let mut k = jdn - jdn1f;
    let jm: i32;
    let jd: i32;
    if k >= 0 {
        if k <= 185 {
            jm = 1 + (k / 31) as i32;
            jd = (k % 31 + 1) as i32;
            return Some(JalaliDate {
                year: jy,
                month: jm as u8,
                day: jd as u8,
            });
        }
        k -= 186;
    } else {
        jy -= 1;
        k += 179;
        if r_leap == 1 {
            k += 1;
        }
    }
    jm = 7 + (k / 30) as i32;
    jd = (k % 30 + 1) as i32;
    if !(1300..=1500).contains(&jy) || !(1..=12).contains(&jm) || !(1..=31).contains(&jd) {
        return None;
    }
    Some(JalaliDate {
        year: jy,
        month: jm as u8,
        day: jd as u8,
    })
}

/// Number of days in a Jalali month; Esfand has 30 only in leap years.
#[must_use]
pub fn days_in_jalali_month(jy: i32, jm: u8) -> Option<u8> {
    if !(1..=12).contains(&jm) {
        return None;
    }
    match jm {
        1..=6 => Some(31),
        7..=11 => Some(30),
        12 => {
            let (leap, _, _) = jal_cal(jy)?;
            Some(if leap == 0 { 30 } else { 29 })
        }
        _ => None,
    }
}

#[must_use]
pub fn is_jalali_leap(jy: i32) -> bool {
    jal_cal(jy).is_some_and(|(leap, _, _)| leap == 0)
}

#[must_use]
pub fn gregorian_to_jalali(gy: i32, gm: u8, gd: u8) -> Option<JalaliDate> {
    if !(1..=12).contains(&gm) || gd == 0 || gd > 31 {
        return None;
    }
    d2j(g2d(gy, gm, gd))
}

#[must_use]
pub fn jalali_to_gregorian(jy: i32, jm: u8, jd: u8) -> Option<GregorianDate> {
    j2d(jy, jm, jd).map(d2g)
}

/// True if `hour` (0..23) falls in the night window [start, end), including windows crossing midnight.
#[must_use]
pub fn night_window_contains(hour: u8, start_hour: u8, end_hour: u8) -> bool {
    if hour > 23 || start_hour > 23 || end_hour > 23 || start_hour == end_hour {
        return false;
    }
    if start_hour < end_hour {
        hour >= start_hour && hour < end_hour
    } else {
        hour >= start_hour || hour < end_hour
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum PlanPresetId {
    Mci,
    Irancell,
    Rightel,
    ShatelMobile,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct PlanPreset {
    pub id: PlanPresetId,
    pub name_key: &'static str,
    pub template_volume_bytes: u64,
    pub template_period_days: u16,
    pub night_start_hour: u8,
    pub night_end_hour: u8,
    pub night_volume_bytes: u64,
    pub guidance_key: &'static str,
}

/// Editable templates only (dated 2026-12-24), never live offers or prices.
#[must_use]
pub fn plan_presets() -> Vec<PlanPreset> {
    vec![
        PlanPreset {
            id: PlanPresetId::Mci,
            name_key: "plan.preset.mci",
            template_volume_bytes: 20_000_000_000,
            template_period_days: 30,
            night_start_hour: 2,
            night_end_hour: 8,
            night_volume_bytes: 0,
            guidance_key: "plan.guidance.ussd_app",
        },
        PlanPreset {
            id: PlanPresetId::Irancell,
            name_key: "plan.preset.irancell",
            template_volume_bytes: 25_000_000_000,
            template_period_days: 30,
            night_start_hour: 0,
            night_end_hour: 8,
            night_volume_bytes: 0,
            guidance_key: "plan.guidance.app_only",
        },
        PlanPreset {
            id: PlanPresetId::Rightel,
            name_key: "plan.preset.rightel",
            template_volume_bytes: 15_000_000_000,
            template_period_days: 30,
            night_start_hour: 2,
            night_end_hour: 8,
            night_volume_bytes: 0,
            guidance_key: "plan.guidance.ussd_app",
        },
        PlanPreset {
            id: PlanPresetId::ShatelMobile,
            name_key: "plan.preset.shatel",
            template_volume_bytes: 10_000_000_000,
            template_period_days: 30,
            night_start_hour: 0,
            night_end_hour: 8,
            night_volume_bytes: 0,
            guidance_key: "plan.guidance.app_only",
        },
    ]
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct PlanInput {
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

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct PlanStatus {
    pub effective_volume_bytes: u64,
    pub effective_used_bytes: u64,
    pub remaining_bytes: u64,
    pub days_left: u16,
    pub daily_pace_bytes: u64,
    pub predicted_days_to_empty: u16,
    pub required_daily_bytes: u64,
    pub exhausted: bool,
    pub predicted_end_jdn: i64,
}

#[must_use]
pub fn compute_plan_status(input: PlanInput, today_jdn: i64) -> PlanStatus {
    let rollover = input.rollover_bytes.min(input.rollover_cap_bytes);
    let effective_volume = input.volume_bytes.saturating_add(rollover);
    let adjusted = i128::from(input.used_bytes) + i128::from(input.manual_offset_bytes);
    let effective_used = adjusted.clamp(0, i128::from(u64::MAX)) as u64;
    let remaining = effective_volume.saturating_sub(effective_used);
    let elapsed = u32::from(input.elapsed_days.max(1));
    let days_left = input
        .period_days
        .saturating_sub(input.elapsed_days.min(input.period_days));
    let daily_pace = effective_used / u64::from(elapsed);
    let predicted_days_to_empty = if remaining == 0 {
        0
    } else if daily_pace == 0 {
        days_left
    } else {
        (remaining / daily_pace).min(u64::from(days_left)) as u16
    };
    let required_daily = if days_left == 0 {
        remaining
    } else {
        remaining / u64::from(days_left)
    };
    PlanStatus {
        effective_volume_bytes: effective_volume,
        effective_used_bytes: effective_used,
        remaining_bytes: remaining,
        days_left,
        daily_pace_bytes: daily_pace,
        predicted_days_to_empty,
        required_daily_bytes: required_daily,
        exhausted: remaining == 0,
        predicted_end_jdn: today_jdn + i64::from(predicted_days_to_empty),
    }
}

/// Warning thresholds and quiet hours (stage 12).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct WarningSettings {
    pub enabled: bool,
    pub thresholds: Vec<u8>,
    pub pace_warning: bool,
    pub quiet_start_hour: u8,
    pub quiet_end_hour: u8,
}

impl Default for WarningSettings {
    fn default() -> Self {
        Self {
            enabled: true,
            thresholds: vec![50, 80, 90, 100],
            pace_warning: true,
            quiet_start_hour: 23,
            quiet_end_hour: 7,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct WarningEvent {
    pub id: String,
    pub kind: &'static str,
    pub threshold_percent: u8,
    pub deliver_notification: bool,
    pub quiet_suppressed: bool,
    pub critical: bool,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct WarningOutput {
    pub events: Vec<WarningEvent>,
    pub new_thresholds: Vec<u8>,
    pub pace_fired: bool,
}

/// Evaluate plan warnings: threshold crossings (once per threshold), pace early warning,
/// quiet-hours suppression for non-critical, and single combined event on big jumps.
#[must_use]
pub fn evaluate_warnings(
    input: PlanInput,
    today_jdn: i64,
    plan_key: &str,
    settings: &WarningSettings,
    already_warned: &[u8],
    pace_warned: bool,
    now_hour: u8,
) -> WarningOutput {
    if !settings.enabled {
        return WarningOutput {
            events: Vec::new(),
            new_thresholds: Vec::new(),
            pace_fired: false,
        };
    }
    let status = compute_plan_status(input, today_jdn);
    let used_pct = if status.effective_volume_bytes > 0 {
        ((status.effective_used_bytes as f64 / status.effective_volume_bytes as f64) * 100.0)
            .round()
            .clamp(0.0, 200.0) as u8
    } else {
        0
    };
    let mut thresholds = settings.thresholds.clone();
    thresholds.sort_unstable();
    thresholds.dedup();
    let crossed: Vec<u8> = thresholds
        .iter()
        .copied()
        .filter(|t| used_pct >= *t && !already_warned.contains(t))
        .collect();
    let mut events = Vec::new();
    if let Some(&highest) = crossed.last() {
        let quiet =
            night_window_contains(now_hour, settings.quiet_start_hour, settings.quiet_end_hour);
        let critical = highest >= 90 || status.exhausted;
        events.push(WarningEvent {
            id: format!("{plan_key}:threshold:{highest}"),
            kind: if status.exhausted || highest >= 100 {
                "exhausted"
            } else {
                "threshold"
            },
            threshold_percent: highest,
            deliver_notification: !quiet || critical,
            quiet_suppressed: quiet && !critical,
            critical,
        });
    }
    let mut pace_fired = false;
    if settings.pace_warning
        && !pace_warned
        && !status.exhausted
        && status.days_left > 0
        && status.daily_pace_bytes > 0
    {
        let projected_days = status.remaining_bytes / status.daily_pace_bytes;
        let early_days = i64::from(status.days_left) - projected_days as i64;
        if early_days >= 2 {
            let quiet =
                night_window_contains(now_hour, settings.quiet_start_hour, settings.quiet_end_hour);
            events.push(WarningEvent {
                id: format!("{plan_key}:pace"),
                kind: "pace",
                threshold_percent: 0,
                deliver_notification: !quiet,
                quiet_suppressed: quiet,
                critical: false,
            });
            pace_fired = !quiet;
        }
    }
    let delivered_thresholds = if events
        .first()
        .is_some_and(|event| event.deliver_notification)
    {
        crossed
    } else {
        Vec::new()
    };
    WarningOutput {
        events,
        new_thresholds: delivered_thresholds,
        pace_fired,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    #[test]
    fn jalali_known_vectors_and_leap_years() {
        assert_eq!(
            gregorian_to_jalali(2024, 3, 20),
            Some(JalaliDate {
                year: 1403,
                month: 1,
                day: 1
            })
        );
        assert_eq!(
            gregorian_to_jalali(2025, 3, 20),
            Some(JalaliDate {
                year: 1403,
                month: 12,
                day: 30
            })
        );
        assert_eq!(
            gregorian_to_jalali(2025, 3, 21),
            Some(JalaliDate {
                year: 1404,
                month: 1,
                day: 1
            })
        );
        assert_eq!(
            gregorian_to_jalali(2021, 3, 21),
            Some(JalaliDate {
                year: 1400,
                month: 1,
                day: 1
            })
        );
        assert!(is_jalali_leap(1399));
        assert!(is_jalali_leap(1403));
        assert!(!is_jalali_leap(1402));
        assert_eq!(days_in_jalali_month(1403, 12), Some(30));
        assert_eq!(days_in_jalali_month(1402, 12), Some(29));
        assert_eq!(
            jalali_to_gregorian(1403, 12, 30),
            Some(GregorianDate {
                year: 2025,
                month: 3,
                day: 20
            })
        );
    }

    #[test]
    fn night_window_crosses_midnight() {
        assert!(night_window_contains(23, 22, 6));
        assert!(night_window_contains(0, 22, 6));
        assert!(night_window_contains(5, 22, 6));
        assert!(!night_window_contains(6, 22, 6));
        assert!(!night_window_contains(12, 22, 6));
        assert!(night_window_contains(3, 2, 8));
        assert!(!night_window_contains(2, 2, 2));
    }

    #[test]
    fn pace_prediction_and_reconciliation_offset() {
        let base = PlanInput {
            volume_bytes: 10_000_000_000,
            rollover_bytes: 2_000_000_000,
            rollover_cap_bytes: 1_500_000_000,
            used_bytes: 4_000_000_000,
            manual_offset_bytes: 500_000_000,
            period_days: 30,
            elapsed_days: 10,
            night_volume_bytes: 0,
            night_used_bytes: 0,
        };
        let st = compute_plan_status(base, g2d(2025, 3, 21));
        assert_eq!(st.effective_volume_bytes, 11_500_000_000);
        assert_eq!(st.effective_used_bytes, 4_500_000_000);
        assert_eq!(st.remaining_bytes, 7_000_000_000);
        assert_eq!(st.days_left, 20);
        assert_eq!(st.daily_pace_bytes, 450_000_000);
        assert_eq!(st.predicted_days_to_empty, 15);
        assert_eq!(st.required_daily_bytes, 350_000_000);
        let exhausted = compute_plan_status(
            PlanInput {
                used_bytes: 20_000_000_000,
                ..base
            },
            g2d(2025, 3, 21),
        );
        assert!(exhausted.exhausted);
        assert_eq!(exhausted.remaining_bytes, 0);
    }

    #[test]
    fn presets_are_editable_templates_for_four_operators() {
        let presets = plan_presets();
        assert_eq!(presets.len(), 4);
        assert!(presets
            .iter()
            .all(|p| p.template_volume_bytes > 0 && p.template_period_days == 30));
        assert!(presets.iter().any(|p| p.name_key == "plan.preset.mci"));
        assert!(presets.iter().any(|p| p.name_key == "plan.preset.shatel"));
    }

    proptest! {
        #[test]
        fn jalali_roundtrip_for_supported_years(jy in 1300i32..=1500, jm in 1u8..=12, jd in 1u8..=29) {
            let jdn = j2d(jy, jm, jd).unwrap();
            prop_assert_eq!(d2j(jdn), Some(JalaliDate { year: jy, month: jm, day: jd }));
            let g = d2g(jdn);
            prop_assert_eq!(g2d(g.year, g.month, g.day), jdn);
        }
    }
    fn warning_input(used: u64) -> PlanInput {
        PlanInput {
            volume_bytes: 10_000_000_000,
            rollover_bytes: 0,
            rollover_cap_bytes: 0,
            used_bytes: used,
            manual_offset_bytes: 0,
            period_days: 30,
            elapsed_days: 10,
            night_volume_bytes: 0,
            night_used_bytes: 0,
        }
    }

    #[test]
    fn warnings_combine_big_jump_and_dedup() {
        let settings = WarningSettings::default();
        let out = evaluate_warnings(
            warning_input(8_500_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[],
            true,
            12,
        );
        assert_eq!(out.events.len(), 1);
        assert_eq!(out.events[0].threshold_percent, 80);
        assert_eq!(out.new_thresholds, vec![50, 80]);
        let again = evaluate_warnings(
            warning_input(8_600_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[50, 80],
            true,
            12,
        );
        assert!(again.events.is_empty());
    }

    #[test]
    fn warnings_quiet_hours_suppress_noncritical_only() {
        let settings = WarningSettings::default();
        let low = evaluate_warnings(
            warning_input(5_500_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[],
            true,
            23,
        );
        assert!(low.events[0].quiet_suppressed);
        assert!(!low.events[0].deliver_notification);
        assert!(low.new_thresholds.is_empty());
        let deferred = evaluate_warnings(
            warning_input(5_500_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &low.new_thresholds,
            low.pace_fired,
            8,
        );
        assert!(deferred.events[0].deliver_notification);
        assert_eq!(deferred.new_thresholds, vec![50]);
        assert!(deferred.pace_fired);
        let high = evaluate_warnings(
            warning_input(9_500_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[],
            true,
            2,
        );
        assert!(!high.events[0].quiet_suppressed);
        assert!(high.events[0].deliver_notification);
    }

    #[test]
    fn warnings_pace_warning_fires_once() {
        let settings = WarningSettings::default();
        // 50% used after 10/30 days -> projected empty at day 20 -> 10 days early.
        let out = evaluate_warnings(
            warning_input(5_000_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[50],
            false,
            12,
        );
        assert!(out.pace_fired);
        let quiet = evaluate_warnings(
            warning_input(5_000_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[50],
            false,
            23,
        );
        assert!(!quiet.pace_fired);
        assert!(quiet.events[0].quiet_suppressed);
        let after_quiet = evaluate_warnings(
            warning_input(5_000_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[50],
            quiet.pace_fired,
            8,
        );
        assert!(after_quiet.pace_fired);
        let again = evaluate_warnings(
            warning_input(5_100_000_000),
            g2d(2025, 3, 21),
            "p",
            &settings,
            &[50],
            true,
            12,
        );
        assert!(!again.pace_fired);
    }

    #[test]
    fn extreme_plan_inputs_never_panic_or_overflow() {
        for volume in [0u64, 1, u64::MAX] {
            for used in [0u64, 1, u64::MAX] {
                let input = PlanInput {
                    volume_bytes: volume,
                    rollover_bytes: u64::MAX,
                    rollover_cap_bytes: u64::MAX,
                    used_bytes: used,
                    manual_offset_bytes: i64::MIN,
                    period_days: 30,
                    elapsed_days: 30,
                    night_volume_bytes: u64::MAX,
                    night_used_bytes: u64::MAX,
                };
                let status = compute_plan_status(input, g2d(2025, 3, 21));
                let _ = status.remaining_bytes;
                let _ = status.predicted_end_jdn;
                let _ = evaluate_warnings(
                    input,
                    g2d(2025, 3, 21),
                    "extreme",
                    &WarningSettings::default(),
                    &[],
                    false,
                    12,
                );
            }
        }
        assert!(days_in_jalali_month(1403, 12) == Some(30));
        assert!(days_in_jalali_month(1403, 13).is_none());
        assert!(j2d(1501, 1, 1).is_none());
    }

    #[test]
    fn warnings_disabled_and_renewal_reset() {
        let settings = WarningSettings {
            enabled: false,
            ..WarningSettings::default()
        };
        let off = evaluate_warnings(
            warning_input(9_900_000_000),
            g2d(2025, 3, 21),
            "p1",
            &settings,
            &[],
            false,
            12,
        );
        assert!(off.events.is_empty());
        let renewed = evaluate_warnings(
            warning_input(0),
            g2d(2025, 3, 21),
            "p2",
            &WarningSettings::default(),
            &[],
            false,
            12,
        );
        assert!(renewed.events.is_empty());
    }
}
