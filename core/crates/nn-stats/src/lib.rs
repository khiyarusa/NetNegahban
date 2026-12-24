#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-stats` — pure statistics and scoring crate.
//!
//! Owns: percentiles/median/jitter/loss, throughput steady-window statistics, gaming and
//! readiness scoring, usage ranking, history series aggregation/downsampling.
//!
//! Must never: open sockets, read clocks, persist data, or allocate in hot inner loops
//! beyond caller-provided buffers.

pub mod series;
pub mod usage;

use nn_core::Micros;

/// Percentile (0.0..=1.0) using linear interpolation on a sorted copy.
/// Caller should reuse buffers in hot paths via `percentile_into`.
#[must_use]
pub fn percentile(samples: &[f64], p: f64) -> Option<f64> {
    if samples.is_empty() || !p.is_finite() || !(0.0..=1.0).contains(&p) {
        return None;
    }
    let mut copy = samples.to_vec();
    percentile_into(&mut copy, p)
}

/// Percentile over a caller-owned mutable buffer (sorted in place, no allocation).
#[must_use]
pub fn percentile_into(buf: &mut [f64], p: f64) -> Option<f64> {
    if buf.is_empty() || !p.is_finite() || !(0.0..=1.0).contains(&p) {
        return None;
    }
    if buf.iter().any(|v| !v.is_finite()) {
        return None;
    }
    buf.sort_by(|a, b| a.total_cmp(b));
    let n = buf.len();
    let rank = p * (n - 1) as f64;
    #[allow(clippy::cast_possible_truncation, clippy::cast_sign_loss)]
    let lo = rank.floor() as usize;
    let hi = rank.ceil().min((n - 1) as f64) as usize;
    let frac = rank - lo as f64;
    let a = buf[lo];
    let b = buf[hi];
    Some(a + (b - a) * frac)
}

#[must_use]
pub fn median(samples: &[f64]) -> Option<f64> {
    percentile(samples, 0.5)
}

#[must_use]
pub fn mean(samples: &[f64]) -> Option<f64> {
    if samples.is_empty() || samples.iter().any(|v| !v.is_finite()) {
        return None;
    }
    let sum: f64 = samples.iter().sum();
    Some(sum / samples.len() as f64)
}

/// Jitter: mean absolute difference between successive RTTs (definition in docs/03).
/// Input is a slice of optional samples; `None` = lost probe, which resets the chain
/// (loss is reported separately, and a lost probe does not create a fake 0 ms jitter).
#[must_use]
pub fn jitter_micros(samples: &[Option<Micros>]) -> Option<f64> {
    let mut prev: Option<u64> = None;
    let mut sum = 0.0f64;
    let mut count = 0u64;
    for s in samples {
        match s {
            Some(v) => {
                if let Some(p) = prev {
                    sum += (v.as_u64() as f64 - p as f64).abs();
                    count += 1;
                }
                prev = Some(v.as_u64());
            }
            None => prev = None,
        }
    }
    if count == 0 {
        None
    } else {
        #[allow(clippy::cast_precision_loss)]
        Some(sum / count as f64)
    }
}

/// Loss in basis points (0..=10_000) = lost / sent.
#[must_use]
pub fn loss_basis_points(lost: u32, sent: u32) -> Option<u16> {
    if sent == 0 || lost > sent {
        return None;
    }
    let bp = (u64::from(lost) * 10_000 + u64::from(sent) / 2) / u64::from(sent);
    #[allow(clippy::cast_possible_truncation)]
    Some(bp.min(10_000) as u16)
}

/// Throughput confidence from sample count and coefficient of variation.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Confidence {
    High,
    Medium,
    Low,
}

impl Confidence {
    #[must_use]
    pub const fn id(self) -> &'static str {
        match self {
            Self::High => "confidence.high",
            Self::Medium => "confidence.medium",
            Self::Low => "confidence.low",
        }
    }
}

/// Confidence rule (docs/03): >=8 steady samples and CV <= 0.25 => High;
/// >=4 samples and CV <= 0.5 => Medium; otherwise Low.
#[must_use]
pub fn throughput_confidence(samples: &[f64]) -> Confidence {
    if samples.len() < 4 {
        return Confidence::Low;
    }
    let Some(m) = mean(samples) else {
        return Confidence::Low;
    };
    if m <= 0.0 {
        return Confidence::Low;
    }
    let variance = samples
        .iter()
        .map(|v| {
            let d = v - m;
            d * d
        })
        .sum::<f64>()
        / samples.len() as f64;
    let cv = variance.sqrt() / m;
    if samples.len() >= 8 && cv <= 0.25 {
        Confidence::High
    } else if cv <= 0.5 {
        Confidence::Medium
    } else {
        Confidence::Low
    }
}

/// Steady-state summary of a throughput trace.
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct ThroughputSummary {
    pub median_bps: f64,
    pub mean_bps: f64,
    pub p95_bps: f64,
    pub samples: u32,
    pub confidence: Confidence,
}

/// Exclude the ramp-up window (first 20% of samples or configured min) and compute
/// median/mean/p95 over the steady window.
#[must_use]
pub fn summarize_throughput(samples: &[f64]) -> Option<ThroughputSummary> {
    if samples.is_empty() || samples.iter().any(|v| !v.is_finite() || *v < 0.0) {
        return None;
    }
    let ramp = (samples.len() / 5).min(samples.len().saturating_sub(1));
    let steady = &samples[ramp..];
    let median_bps = median(steady)?;
    let mean_bps = mean(steady)?;
    let p95_bps = percentile(steady, 0.95)?;
    Some(ThroughputSummary {
        median_bps,
        mean_bps,
        p95_bps,
        samples: u32::try_from(steady.len()).unwrap_or(u32::MAX),
        confidence: throughput_confidence(steady),
    })
}

/// Downsample a series to at most `max_points` preserving local min/max peaks.
/// Deterministic; used for UI charts (no allocation in caller's draw path).
#[must_use]
pub fn downsample_min_max(values: &[f64], max_points: usize) -> Vec<f64> {
    if values.len() <= max_points || max_points < 4 {
        return values.to_vec();
    }
    let buckets = max_points / 2;
    let mut out = Vec::with_capacity(buckets * 2);
    let len = values.len();
    for b in 0..buckets {
        let start = b * len / buckets;
        let end = ((b + 1) * len / buckets).max(start + 1).min(len);
        let slice = &values[start..end];
        let mut min = f64::INFINITY;
        let mut max = f64::NEG_INFINITY;
        for &v in slice {
            if v < min {
                min = v;
            }
            if v > max {
                max = v;
            }
        }
        if min.is_finite() && max.is_finite() {
            out.push(min);
            out.push(max);
        }
    }
    out.truncate(max_points);
    out
}

/// Bufferbloat interpretation bands (docs/03 §Stage 07): added loaded latency over idle.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum BufferbloatGrade {
    A,
    B,
    C,
    D,
    E,
    F,
}

impl BufferbloatGrade {
    #[must_use]
    pub const fn id(self) -> &'static str {
        match self {
            Self::A => "grade.a",
            Self::B => "grade.b",
            Self::C => "grade.c",
            Self::D => "grade.d",
            Self::E => "grade.e",
            Self::F => "grade.f",
        }
    }
}

/// Grade from added latency in milliseconds: A<=30, B<=60, C<=100, D<=150, E<=250, F>250.
#[must_use]
pub fn grade_for_loaded_delta_ms(delta_ms: f64) -> Option<BufferbloatGrade> {
    if !delta_ms.is_finite() || delta_ms < 0.0 {
        return None;
    }
    Some(if delta_ms <= 30.0 {
        BufferbloatGrade::A
    } else if delta_ms <= 60.0 {
        BufferbloatGrade::B
    } else if delta_ms <= 100.0 {
        BufferbloatGrade::C
    } else if delta_ms <= 150.0 {
        BufferbloatGrade::D
    } else if delta_ms <= 250.0 {
        BufferbloatGrade::E
    } else {
        BufferbloatGrade::F
    })
}

#[derive(Debug, Clone, PartialEq)]
pub struct GamingScore {
    pub score: u32,
    pub band: &'static str,
    pub ping_component: u32,
    pub jitter_component: u32,
    pub loss_component: u32,
    pub spike_component: u32,
}

fn linear_score(value: f64, worst: f64) -> f64 {
    if !value.is_finite() || value < 0.0 || worst <= 0.0 {
        return 0.0;
    }
    (1.0 - value / worst).clamp(0.0, 1.0)
}

/// Explainable gaming stability score 0-100 from measured ping/jitter/loss/spikes.
#[must_use]
pub fn gaming_score(
    ping_ms: f64,
    jitter_ms: f64,
    loss_bp: u16,
    spikes: u32,
    samples: u32,
) -> Option<GamingScore> {
    if samples == 0
        || !ping_ms.is_finite()
        || !jitter_ms.is_finite()
        || ping_ms < 0.0
        || jitter_ms < 0.0
    {
        return None;
    }
    let ping_c = (linear_score(ping_ms, 150.0) * 100.0).round() as u32;
    let jitter_c = (linear_score(jitter_ms, 80.0) * 100.0).round() as u32;
    let loss_c = (linear_score(f64::from(loss_bp) / 100.0, 10.0) * 100.0).round() as u32;
    let spike_rate = (spikes.min(samples) as f64 / samples as f64) * 100.0;
    let spike_c = (linear_score(spike_rate, 30.0) * 100.0).round() as u32;
    let score = ((ping_c as f64 * 0.40)
        + (jitter_c as f64 * 0.25)
        + (loss_c as f64 * 0.25)
        + (spike_c as f64 * 0.10))
        .round() as u32;
    let band = if score >= 85 {
        "excellent"
    } else if score >= 70 {
        "good"
    } else if score >= 50 {
        "fair"
    } else {
        "poor"
    };
    Some(GamingScore {
        score: score.min(100),
        band,
        ping_component: ping_c,
        jitter_component: jitter_c,
        loss_component: loss_c,
        spike_component: spike_c,
    })
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ReadinessItem {
    pub id: &'static str,
    pub score: u32,
    pub verdict: &'static str,
    pub limiting_factor: &'static str,
}

fn ratio_score(value: f64, required: f64) -> u32 {
    if !value.is_finite() || value <= 0.0 || required <= 0.0 {
        return 0;
    }
    ((value / required).clamp(0.0, 1.0) * 100.0).round() as u32
}

fn latency_score(value_ms: f64, good: f64, bad: f64) -> u32 {
    if !value_ms.is_finite() || value_ms < 0.0 {
        return 0;
    }
    if value_ms <= good {
        100
    } else if value_ms >= bad {
        0
    } else {
        (((bad - value_ms) / (bad - good)) * 100.0).round() as u32
    }
}

/// Call/streaming readiness scores with required thresholds and limiting factor.
#[must_use]
#[allow(clippy::vec_init_then_push)]
pub fn readiness_scores(
    download_bps: u64,
    upload_bps: u64,
    ping_ms: f64,
    jitter_ms: f64,
    loss_bp: u16,
) -> Vec<ReadinessItem> {
    let down_mbps = download_bps as f64 / 1_000_000.0;
    let up_mbps = upload_bps as f64 / 1_000_000.0;
    let call_components = [
        ("upload", ratio_score(up_mbps, 0.75)),
        ("download", ratio_score(down_mbps, 1.5)),
        ("ping", latency_score(ping_ms, 80.0, 250.0)),
        ("jitter", latency_score(jitter_ms, 20.0, 80.0)),
        ("loss", ratio_score(1.0 - loss_bp as f64 / 10_000.0, 0.98)),
    ];
    let mut items = Vec::new();
    items.push(readiness_item("video_call", 1.5, 0.75, &call_components));
    items.push(readiness_item(
        "streaming_sd",
        3.0,
        0.0,
        &[
            ("download", ratio_score(down_mbps, 3.0)),
            ("ping", latency_score(ping_ms, 120.0, 400.0)),
        ],
    ));
    items.push(readiness_item(
        "streaming_hd",
        8.0,
        0.0,
        &[
            ("download", ratio_score(down_mbps, 8.0)),
            ("ping", latency_score(ping_ms, 120.0, 400.0)),
        ],
    ));
    items.push(readiness_item(
        "streaming_4k",
        25.0,
        0.0,
        &[
            ("download", ratio_score(down_mbps, 25.0)),
            ("ping", latency_score(ping_ms, 120.0, 400.0)),
        ],
    ));
    items.push(readiness_item(
        "browsing",
        2.0,
        0.0,
        &[
            ("download", ratio_score(down_mbps, 2.0)),
            ("ping", latency_score(ping_ms, 100.0, 350.0)),
        ],
    ));
    items
}

fn readiness_item(
    id: &'static str,
    _down: f64,
    _up: f64,
    components: &[(&'static str, u32)],
) -> ReadinessItem {
    let (limiting, min_score) = components
        .iter()
        .min_by_key(|(_, score)| *score)
        .copied()
        .unwrap_or(("unknown", 0));
    let score = min_score;
    let verdict = if score >= 85 {
        "ready"
    } else if score >= 60 {
        "limited"
    } else {
        "not_ready"
    };
    ReadinessItem {
        id,
        score,
        verdict,
        limiting_factor: if score >= 85 { "none" } else { limiting },
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    fn naive_percentile(samples: &[f64], p: f64) -> f64 {
        let mut s = samples.to_vec();
        s.sort_by(|a, b| a.total_cmp(b));
        let rank = p * (s.len() - 1) as f64;
        let lo = rank.floor() as usize;
        let hi = rank.ceil() as usize;
        s[lo] + (s[hi] - s[lo]) * (rank - lo as f64)
    }

    proptest! {
        #[test]
        fn percentile_matches_naive(v in prop::collection::vec(-1000.0f64..1000.0, 1..200), pct in 0u8..=100) {
            let p = f64::from(pct) / 100.0;
            let got = percentile(&v, p).unwrap();
            let want = naive_percentile(&v, p);
            prop_assert!((got - want).abs() < 1e-9);
        }
    }

    #[test]
    fn median_handles_even_and_odd() {
        assert_eq!(median(&[1.0, 3.0, 2.0]), Some(2.0));
        assert_eq!(median(&[1.0, 4.0, 2.0, 3.0]), Some(2.5));
        assert_eq!(median(&[]), None);
        assert_eq!(median(&[f64::NAN]), None);
    }

    #[test]
    fn jitter_is_mean_abs_successive_difference() {
        let s = [
            Some(Micros::new(10_000)),
            Some(Micros::new(15_000)),
            Some(Micros::new(12_000)),
        ];
        // |15-10| = 5000, |12-15| = 3000 => mean 4000
        assert!((jitter_micros(&s).unwrap() - 4000.0).abs() < 1e-9);
        // loss resets the chain
        let s2 = [Some(Micros::new(10_000)), None, Some(Micros::new(30_000))];
        assert!(jitter_micros(&s2).is_none());
    }

    #[test]
    fn loss_and_confidence_bounds() {
        assert_eq!(loss_basis_points(0, 10), Some(0));
        assert_eq!(loss_basis_points(10, 10), Some(10_000));
        assert_eq!(loss_basis_points(1, 3), Some(3333));
        assert_eq!(loss_basis_points(1, 0), None);
        assert_eq!(throughput_confidence(&[1.0]), Confidence::Low);
        assert_eq!(throughput_confidence(&[100.0; 8]), Confidence::High);
        assert_eq!(
            throughput_confidence(&[10.0, 40.0, 10.0, 40.0]),
            Confidence::Low
        );
    }

    #[test]
    fn throughput_summary_excludes_ramp() {
        let mut v = vec![1000.0; 2]; // ramp spike should not dominate
        v.extend(std::iter::repeat_n(100.0, 10));
        let s = summarize_throughput(&v).unwrap();
        assert!((s.median_bps - 100.0).abs() < 1e-9);
        assert_eq!(s.samples, 10);
    }

    #[test]
    fn bufferbloat_grade_boundaries() {
        assert_eq!(grade_for_loaded_delta_ms(0.0), Some(BufferbloatGrade::A));
        assert_eq!(grade_for_loaded_delta_ms(30.0), Some(BufferbloatGrade::A));
        assert_eq!(grade_for_loaded_delta_ms(30.1), Some(BufferbloatGrade::B));
        assert_eq!(grade_for_loaded_delta_ms(60.0), Some(BufferbloatGrade::B));
        assert_eq!(grade_for_loaded_delta_ms(100.0), Some(BufferbloatGrade::C));
        assert_eq!(grade_for_loaded_delta_ms(150.0), Some(BufferbloatGrade::D));
        assert_eq!(grade_for_loaded_delta_ms(250.0), Some(BufferbloatGrade::E));
        assert_eq!(grade_for_loaded_delta_ms(250.1), Some(BufferbloatGrade::F));
        assert_eq!(grade_for_loaded_delta_ms(-1.0), None);
        assert_eq!(grade_for_loaded_delta_ms(f64::NAN), None);
    }

    #[test]
    fn downsample_preserves_peaks_and_cap() {
        let mut v: Vec<f64> = (0..500).map(|i| (i as f64).sin()).collect();
        v[250] = 100.0;
        let out = downsample_min_max(&v, 120);
        assert!(out.len() <= 120);
        assert!(out.iter().any(|x| (*x - 100.0).abs() < 1e-9));
        assert!(downsample_min_max(&v[..10], 120).len() == 10);
    }
    #[test]
    fn gaming_score_bands_and_components() {
        let perfect = gaming_score(10.0, 2.0, 0, 0, 10).unwrap();
        assert!(perfect.score >= 85);
        assert_eq!(perfect.band, "excellent");
        let poor = gaming_score(200.0, 120.0, 900, 6, 10).unwrap();
        assert!(poor.score < 50);
        assert_eq!(poor.band, "poor");
        assert!(gaming_score(f64::NAN, 1.0, 0, 0, 10).is_none());
        assert!(gaming_score(10.0, 1.0, 0, 0, 0).is_none());
    }
    #[test]
    fn readiness_scores_have_limiting_factor_and_thresholds() {
        let good = readiness_scores(30_000_000, 5_000_000, 30.0, 8.0, 0);
        assert_eq!(good.len(), 5);
        assert!(good.iter().all(|i| i.verdict == "ready"));
        let bad = readiness_scores(1_000_000, 200_000, 300.0, 90.0, 500);
        let call = bad.iter().find(|i| i.id == "video_call").unwrap();
        assert_eq!(call.verdict, "not_ready");
        assert_ne!(call.limiting_factor, "none");
        let four_k = bad.iter().find(|i| i.id == "streaming_4k").unwrap();
        assert_eq!(four_k.limiting_factor, "download");
    }
}
