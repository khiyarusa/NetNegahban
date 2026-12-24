//! Usage ranking and reconciliation (stage 10). Pure math; Kotlin supplies device
//! totals and per-app snapshot from NetworkStatsManager, Rust ranks and checks invariants.

use std::cmp::Ordering;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct AppUsageInput {
    pub package_name: String,
    pub total_bytes: u64,
    pub foreground_bytes: u64,
    pub background_bytes: u64,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct RankedApp {
    pub package_name: String,
    pub total_bytes: u64,
    pub foreground_bytes: u64,
    pub background_bytes: u64,
    pub share_bp: u16,
    pub rank: u32,
    pub spike: bool,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct UsageSummary {
    pub apps_total_bytes: u64,
    pub device_total_bytes: u64,
    /// device_total - apps_total (signed; positive means unaccounted usage).
    pub reconciliation_diff_bytes: i64,
    pub ranked: Vec<RankedApp>,
}

pub fn rank_usage(
    apps: &[AppUsageInput],
    device_total_bytes: u64,
    median_app_bytes: u64,
) -> UsageSummary {
    let apps_total: u64 = apps
        .iter()
        .map(|a| a.total_bytes)
        .fold(0u64, u64::saturating_add);
    let denominator = apps_total.max(device_total_bytes).max(1);
    let mut sorted: Vec<&AppUsageInput> = apps.iter().filter(|a| a.total_bytes > 0).collect();
    sorted.sort_by(|a, b| {
        b.total_bytes
            .cmp(&a.total_bytes)
            .then_with(|| a.package_name.cmp(&b.package_name))
    });
    let ranked = sorted
        .into_iter()
        .enumerate()
        .map(|(i, a)| {
            let share =
                (u128::from(a.total_bytes) * 10_000 / u128::from(denominator)).min(10_000) as u16;
            let spike = median_app_bytes > 0
                && a.total_bytes > median_app_bytes.saturating_mul(3)
                && a.total_bytes > 50_000_000;
            RankedApp {
                package_name: a.package_name.clone(),
                total_bytes: a.total_bytes,
                foreground_bytes: a.foreground_bytes.min(a.total_bytes),
                background_bytes: a.background_bytes.min(a.total_bytes),
                share_bp: share,
                rank: (i as u32) + 1,
                spike,
            }
        })
        .collect();
    UsageSummary {
        apps_total_bytes: apps_total,
        device_total_bytes,
        reconciliation_diff_bytes: (device_total_bytes as i128 - apps_total as i128)
            .clamp(i128::from(i64::MIN), i128::from(i64::MAX))
            as i64,
        ranked,
    }
}

#[allow(dead_code)]
pub fn compare_bytes(a: u64, b: u64) -> Ordering {
    a.cmp(&b)
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    fn app(name: &str, bytes: u64) -> AppUsageInput {
        AppUsageInput {
            package_name: name.to_owned(),
            total_bytes: bytes,
            foreground_bytes: bytes / 2,
            background_bytes: bytes - bytes / 2,
        }
    }

    #[test]
    fn ranking_is_stable_and_shares_bound() {
        let apps = vec![
            app("b.app", 500),
            app("a.app", 500),
            app("c.app", 100),
            app("z.app", 0),
        ];
        let summary = rank_usage(&apps, 1_200, 100);
        assert_eq!(summary.apps_total_bytes, 1_100);
        assert_eq!(summary.reconciliation_diff_bytes, 100);
        assert_eq!(summary.ranked.len(), 3);
        assert_eq!(summary.ranked[0].package_name, "a.app");
        assert_eq!(summary.ranked[1].package_name, "b.app");
        assert!(summary.ranked.iter().all(|r| r.share_bp <= 10_000));
    }

    #[test]
    fn spike_requires_both_ratio_and_absolute_size() {
        let summary = rank_usage(&[app("big.app", 200_000_000)], 200_000_000, 10_000_000);
        assert!(summary.ranked[0].spike);
        let small = rank_usage(&[app("small.app", 1_000_000)], 1_000_000, 100_000);
        assert!(!small.ranked[0].spike);
    }

    proptest! {
        #[test]
        fn ranking_never_panics_and_invariants_hold(bytes in proptest::collection::vec(0u64..1_000_000_000, 0..40), total in 0u64..10_000_000_000) {
            let apps: Vec<AppUsageInput> = bytes.iter().enumerate().map(|(i, b)| app(&format!("p{i}.app"), *b)).collect();
            let s = rank_usage(&apps, total, 1_000_000);
            prop_assert!(s.ranked.iter().all(|r| r.share_bp <= 10_000));
            for w in s.ranked.windows(2) { prop_assert!(w[0].total_bytes >= w[1].total_bytes); }
            prop_assert_eq!(s.apps_total_bytes, bytes.iter().sum::<u64>());
        }
    }
}
