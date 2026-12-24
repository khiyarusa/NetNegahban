//! Mobile signal metric interpretation (stage 15): per-metric bands and combined verdict.
//! Thresholds documented in docs/03 §8; every metric is Option (unavailable stays unavailable).

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MetricBand {
    Excellent,
    Good,
    Fair,
    Poor,
    Unknown,
}

impl MetricBand {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Excellent => "excellent",
            Self::Good => "good",
            Self::Fair => "fair",
            Self::Poor => "poor",
            Self::Unknown => "unknown",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SignalVerdict {
    Strong,
    Good,
    Congested,
    Weak,
    Unknown,
}

impl SignalVerdict {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Strong => "strong",
            Self::Good => "good",
            Self::Congested => "congested",
            Self::Weak => "weak",
            Self::Unknown => "unknown",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct SignalSample {
    pub rsrp_dbm: Option<i32>,
    pub rsrq_db: Option<i32>,
    pub sinr_db: Option<f32>,
    pub level: Option<u8>,
}

impl SignalSample {
    #[must_use]
    pub const fn empty() -> Self {
        Self {
            rsrp_dbm: None,
            rsrq_db: None,
            sinr_db: None,
            level: None,
        }
    }
}

#[must_use]
pub fn band_rsrp(value: i32) -> MetricBand {
    if value >= -85 {
        MetricBand::Excellent
    } else if value >= -95 {
        MetricBand::Good
    } else if value >= -105 {
        MetricBand::Fair
    } else {
        MetricBand::Poor
    }
}

#[must_use]
pub fn band_rsrq(value: i32) -> MetricBand {
    if value >= -10 {
        MetricBand::Excellent
    } else if value >= -15 {
        MetricBand::Good
    } else if value >= -20 {
        MetricBand::Fair
    } else {
        MetricBand::Poor
    }
}

#[must_use]
pub fn band_sinr(value: f32) -> MetricBand {
    if !value.is_finite() {
        return MetricBand::Unknown;
    }
    if value >= 20.0 {
        MetricBand::Excellent
    } else if value >= 13.0 {
        MetricBand::Good
    } else if value >= 0.0 {
        MetricBand::Fair
    } else {
        MetricBand::Poor
    }
}

#[must_use]
pub fn band_level(level: u8) -> MetricBand {
    match level {
        4 => MetricBand::Excellent,
        3 => MetricBand::Good,
        2 => MetricBand::Fair,
        1 => MetricBand::Poor,
        _ => MetricBand::Unknown,
    }
}

#[must_use]
pub fn verdict(sample: &SignalSample) -> SignalVerdict {
    let rsrp = sample.rsrp_dbm.map(band_rsrp);
    let rsrq = sample.rsrq_db.map(band_rsrq);
    let sinr = sample.sinr_db.map(band_sinr);
    let level = sample.level.map(band_level);
    let strength = rsrp.or(level);
    let quality = sinr.or(rsrq);
    match (strength, quality) {
        (None, None) => SignalVerdict::Unknown,
        (Some(s), Some(q)) => {
            let s_good = matches!(s, MetricBand::Excellent | MetricBand::Good);
            let q_bad = matches!(q, MetricBand::Fair | MetricBand::Poor);
            if s_good && q_bad {
                SignalVerdict::Congested
            } else if matches!(s, MetricBand::Excellent)
                && matches!(q, MetricBand::Excellent | MetricBand::Good)
            {
                SignalVerdict::Strong
            } else if s_good {
                SignalVerdict::Good
            } else if matches!(s, MetricBand::Poor) || matches!(q, MetricBand::Poor) {
                SignalVerdict::Weak
            } else {
                SignalVerdict::Good
            }
        }
        (Some(s), None) => match s {
            MetricBand::Excellent => SignalVerdict::Strong,
            MetricBand::Good => SignalVerdict::Good,
            MetricBand::Fair => SignalVerdict::Good,
            MetricBand::Poor => SignalVerdict::Weak,
            MetricBand::Unknown => SignalVerdict::Unknown,
        },
        (None, Some(q)) => match q {
            MetricBand::Excellent | MetricBand::Good => SignalVerdict::Good,
            MetricBand::Fair => SignalVerdict::Good,
            MetricBand::Poor => SignalVerdict::Weak,
            MetricBand::Unknown => SignalVerdict::Unknown,
        },
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn thresholds_every_boundary() {
        assert_eq!(band_rsrp(-85), MetricBand::Excellent);
        assert_eq!(band_rsrp(-86), MetricBand::Good);
        assert_eq!(band_rsrp(-95), MetricBand::Good);
        assert_eq!(band_rsrp(-96), MetricBand::Fair);
        assert_eq!(band_rsrp(-105), MetricBand::Fair);
        assert_eq!(band_rsrp(-106), MetricBand::Poor);
        assert_eq!(band_rsrq(-10), MetricBand::Excellent);
        assert_eq!(band_rsrq(-15), MetricBand::Good);
        assert_eq!(band_rsrq(-20), MetricBand::Fair);
        assert_eq!(band_rsrq(-21), MetricBand::Poor);
        assert_eq!(band_sinr(20.0), MetricBand::Excellent);
        assert_eq!(band_sinr(13.0), MetricBand::Good);
        assert_eq!(band_sinr(0.0), MetricBand::Fair);
        assert_eq!(band_sinr(-1.0), MetricBand::Poor);
        assert_eq!(band_sinr(f32::NAN), MetricBand::Unknown);
    }

    #[test]
    fn combined_verdict_matrix() {
        let strong = SignalSample {
            rsrp_dbm: Some(-80),
            rsrq_db: Some(-9),
            sinr_db: Some(22.0),
            level: Some(4),
        };
        assert_eq!(verdict(&strong), SignalVerdict::Strong);
        let congested = SignalSample {
            rsrp_dbm: Some(-80),
            rsrq_db: None,
            sinr_db: Some(2.0),
            level: Some(4),
        };
        assert_eq!(verdict(&congested), SignalVerdict::Congested);
        let weak = SignalSample::empty();
        assert_eq!(verdict(&weak), SignalVerdict::Unknown);
        let poor = SignalSample {
            rsrp_dbm: Some(-115),
            rsrq_db: None,
            sinr_db: None,
            level: Some(1),
        };
        assert_eq!(verdict(&poor), SignalVerdict::Weak);
    }

    #[test]
    fn missing_metrics_stay_unknown() {
        let only_level = SignalSample {
            rsrp_dbm: None,
            rsrq_db: None,
            sinr_db: None,
            level: Some(3),
        };
        assert_eq!(verdict(&only_level), SignalVerdict::Good);
        assert_eq!(band_sinr(f32::INFINITY), MetricBand::Unknown);
    }
}
