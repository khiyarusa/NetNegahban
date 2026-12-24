//! Series aggregation for usage history charts (stage 13).
//! Pure functions: bucket sums preserve totals, downsampling keeps peaks, week starts Saturday.

/// Fill/aggregate day-keyed values into fixed buckets of `bucket_days` (>=1).
/// Values carry a day offset; output length is `ceil((max_offset+1)/bucket_days)`.
#[must_use]
pub fn bucket_days(values: &[(u32, u64)], bucket_days: u32) -> Vec<u64> {
    let width = bucket_days.max(1);
    let mut max_bucket = 0u32;
    for &(offset, _) in values {
        let b = offset / width;
        if b + 1 > max_bucket {
            max_bucket = b + 1;
        }
    }
    let mut out = vec![0u64; max_bucket as usize];
    for &(offset, value) in values {
        out[(offset / width) as usize] = out[(offset / width) as usize].saturating_add(value);
    }
    out
}

/// Saturday-start week bucket: day 0 is Saturday (Iranian week), returns week totals.
#[must_use]
pub fn week_buckets_saturday(daily: &[u64]) -> Vec<u64> {
    let mut out = Vec::new();
    for chunk in daily.chunks(7) {
        out.push(chunk.iter().copied().fold(0u64, u64::saturating_add));
    }
    out
}

/// Percent change from previous to current; None when previous is zero/non-finite.
#[must_use]
pub fn trend_percent(previous: f64, current: f64) -> Option<f64> {
    if !previous.is_finite() || !current.is_finite() || previous <= 0.0 {
        return None;
    }
    Some(((current - previous) / previous) * 100.0)
}

/// Downsample u64 series preserving peak (max) in each bucket, capped at `max_points`.
#[must_use]
pub fn downsample_max(values: &[u64], max_points: usize) -> Vec<u64> {
    if values.len() <= max_points || max_points == 0 {
        return values.to_vec();
    }
    let len = values.len();
    let mut out = Vec::with_capacity(max_points);
    for i in 0..max_points {
        let start = i * len / max_points;
        let end = ((i + 1) * len / max_points).max(start + 1).min(len);
        out.push(values[start..end].iter().copied().max().unwrap_or(0));
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    #[test]
    fn bucket_preserves_totals_and_aligns() {
        let values = vec![(0, 10), (1, 20), (6, 5), (7, 7), (8, 8)];
        let out = bucket_days(&values, 7);
        assert_eq!(out, vec![35, 15]);
        assert_eq!(out.iter().sum::<u64>(), 50);
    }

    #[test]
    fn saturday_week_and_trend() {
        let daily: Vec<u64> = (1..=10).collect();
        assert_eq!(week_buckets_saturday(&daily), vec![28, 27]);
        assert_eq!(trend_percent(10.0, 12.0), Some(20.0));
        assert_eq!(trend_percent(0.0, 12.0), None);
    }

    #[test]
    fn downsample_keeps_peaks_and_cap() {
        let mut v = vec![1u64; 500];
        v[250] = 999;
        let out = downsample_max(&v, 50);
        assert_eq!(out.len(), 50);
        assert!(out.contains(&999));
        assert_eq!(downsample_max(&v[..10], 50).len(), 10);
    }

    proptest! {
        #[test]
        fn bucketing_never_loses_bytes(values in prop::collection::vec((0u32..500, 0u64..1_000_000), 0..200)) {
            let out = bucket_days(&values, 7);
            let input_sum: u64 = values.iter().map(|(_, v)| *v).sum();
            prop_assert_eq!(out.iter().sum::<u64>(), input_sum);
            prop_assert!(downsample_max(&out, 32).len() <= out.len());
        }
    }
}
