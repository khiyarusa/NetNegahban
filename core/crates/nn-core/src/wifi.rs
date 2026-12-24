//! Pure Wi-Fi channel congestion scoring and recommendation (stage 14).

#[derive(Debug, Clone, PartialEq)]
pub struct WifiNetwork {
    pub id: String,
    pub channel: u8,
    pub frequency_mhz: u16,
    pub signal_dbm: i32,
    pub width_mhz: u16,
    pub is_own: bool,
}

#[derive(Debug, Clone, PartialEq)]
pub struct ChannelScore {
    pub channel: u8,
    pub band: &'static str,
    pub congestion: f64,
    pub own_network: bool,
}

#[derive(Debug, Clone, PartialEq)]
pub struct WifiAnalysis {
    pub scores: Vec<ChannelScore>,
    pub recommended_channel: u8,
    pub recommended_band: &'static str,
    pub confidence: f64,
    pub reason: &'static str,
}

fn signal_weight(dbm: i32) -> f64 {
    let dbm = dbm.clamp(-100, -20) as f64;
    10f64.powf((dbm + 100.0) / 20.0)
}

fn overlap_weight(a: u8, b: u8, width: u8, is_5: bool) -> f64 {
    if is_5 {
        if a == b {
            1.0
        } else if a.abs_diff(b) <= 2 {
            0.45
        } else {
            0.0
        }
    } else {
        let diff = a.abs_diff(b);
        let span = (width / 5).max(1) as u32 + 4;
        if diff > span as u8 && diff > 4 {
            0.0
        } else if diff == 0 {
            1.0
        } else {
            let total_span = 8.0;
            (1.0 - diff as f64 / (total_span + 1.0)).max(0.0)
        }
    }
}

fn is_5ghz(n: &WifiNetwork) -> bool {
    n.frequency_mhz >= 4900 || n.channel > 14
}

/// Score candidate channels from scan results; lower congestion is better.
pub fn analyze_channels(networks: &[WifiNetwork]) -> WifiAnalysis {
    let has_5 = networks.iter().any(is_5ghz);
    let cand_24: Vec<u8> = vec![1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13];
    let cand_5: Vec<u8> = vec![36, 40, 44, 48, 149, 153, 157, 161];
    let mut scores = Vec::new();
    for &ch in &cand_24 {
        let mut score = 0.0;
        let mut own = false;
        for n in networks {
            if is_5ghz(n) {
                continue;
            }
            let w = signal_weight(n.signal_dbm);
            score += w * overlap_weight(ch, n.channel, (n.width_mhz / 5).max(1) as u8, false);
            if n.is_own && n.channel == ch {
                own = true;
            }
        }
        scores.push(ChannelScore {
            channel: ch,
            band: "2.4ghz",
            congestion: score,
            own_network: own,
        });
    }
    if has_5 {
        for &ch in &cand_5 {
            let mut score = 0.0;
            let mut own = false;
            for n in networks {
                if !is_5ghz(n) {
                    continue;
                }
                let w = signal_weight(n.signal_dbm);
                score += w * overlap_weight(ch, n.channel, (n.width_mhz / 20).max(1) as u8, true);
                if n.is_own && n.channel == ch {
                    own = true;
                }
            }
            scores.push(ChannelScore {
                channel: ch,
                band: "5ghz",
                congestion: score,
                own_network: own,
            });
        }
    }
    let prefer_5 = has_5 && networks.iter().any(is_5ghz);
    let best = scores
        .iter()
        .filter(|s| !prefer_5 || s.band == "5ghz")
        .filter(|s| s.band == "5ghz" || matches!(s.channel, 1 | 6 | 11))
        .min_by(|a, b| {
            a.congestion
                .partial_cmp(&b.congestion)
                .unwrap_or(std::cmp::Ordering::Equal)
                .then_with(|| a.channel.cmp(&b.channel))
        })
        .cloned()
        .unwrap_or(ChannelScore {
            channel: 1,
            band: "2.4ghz",
            congestion: 0.0,
            own_network: false,
        });
    let sorted: Vec<f64> = scores.iter().map(|s| s.congestion).collect();
    let total: f64 = sorted.iter().sum();
    let confidence = if scores.len() <= 1 || total <= 0.0 {
        0.5
    } else {
        let avg = total / scores.len() as f64;
        let margin = scores
            .iter()
            .map(|s| s.congestion)
            .fold(f64::INFINITY, f64::min);
        let rel = ((avg - margin) / avg).clamp(0.0, 1.0);
        (0.55 + 0.4 * rel).clamp(0.55, 0.95)
    };
    WifiAnalysis {
        scores,
        recommended_channel: best.channel,
        recommended_band: best.band,
        confidence,
        reason: if best.band == "5ghz" {
            "less_crowded_5ghz"
        } else {
            "least_overlap"
        },
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn n(id: &str, ch: u8, dbm: i32, own: bool) -> WifiNetwork {
        WifiNetwork {
            id: id.into(),
            channel: ch,
            frequency_mhz: if ch > 14 { 5180 } else { 2437 },
            signal_dbm: dbm,
            width_mhz: 20,
            is_own: own,
        }
    }

    #[test]
    fn crowded_channel_6_recommends_clean_channel() {
        let nets = vec![
            n("own", 6, -55, true),
            n("a", 6, -50, false),
            n("b", 6, -60, false),
            n("c", 5, -65, false),
        ];
        let out = analyze_channels(&nets);
        assert_eq!(out.recommended_channel, 11);
        assert_eq!(out.recommended_band, "2.4ghz");
        let ch6 = out.scores.iter().find(|s| s.channel == 6).unwrap();
        let ch1 = out.scores.iter().find(|s| s.channel == 1).unwrap();
        assert!(ch6.congestion > ch1.congestion);
        assert!(ch6.own_network);
        assert!(out.confidence >= 0.55 && out.confidence <= 0.95);
    }

    #[test]
    fn empty_channel_11_wins_over_adjacent() {
        let nets = vec![n("a", 1, -50, false), n("b", 2, -55, false)];
        let out = analyze_channels(&nets);
        assert_eq!(out.recommended_channel, 11);
    }

    #[test]
    fn five_ghz_width_aware_prefers_least_congested() {
        let nets = vec![
            n("a", 36, -50, false),
            n("b", 40, -55, false),
            n("own5", 149, -60, true),
        ];
        let out = analyze_channels(&nets);
        assert_eq!(out.recommended_band, "5ghz");
        assert_eq!(out.recommended_channel, 44);
        let c36 = out.scores.iter().find(|s| s.channel == 36).unwrap();
        let c44 = out.scores.iter().find(|s| s.channel == 44).unwrap();
        assert!(c36.congestion > c44.congestion);
    }
}
