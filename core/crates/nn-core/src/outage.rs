//! Outage/quality episode detection from connection-state samples (stage 16).
//! Pure state machine with honest inferred flags for gaps while the app was not running.

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct OutageSample {
    pub now_ms: u64,
    pub transport_none: bool,
    pub validated: bool,
    pub captive_portal: bool,
    pub signal_poor: bool,
    pub foreground: bool,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct OutageEpisode {
    pub id: String,
    pub kind: &'static str,
    pub start_ms: u64,
    pub end_ms: Option<u64>,
    pub inferred: bool,
}

fn classify(s: &OutageSample) -> Option<&'static str> {
    if s.transport_none {
        Some("transport_loss")
    } else if s.captive_portal {
        Some("captive_portal")
    } else if !s.validated {
        Some("internet_loss")
    } else if s.signal_poor {
        Some("quality_drop")
    } else {
        None
    }
}

/// Detect contiguous outage/quality episodes. Samples must be chronological.
#[must_use]
pub fn detect_episodes(samples: &[OutageSample], gap_threshold_ms: u64) -> Vec<OutageEpisode> {
    let mut episodes = Vec::new();
    let mut current: Option<(&'static str, u64, bool)> = None;
    let mut prev_ms: Option<u64> = None;
    for s in samples {
        let gap = prev_ms.is_some_and(|p| s.now_ms.saturating_sub(p) > gap_threshold_ms);
        if gap {
            if let Some((kind, start, _inferred)) = current.take() {
                episodes.push(OutageEpisode {
                    id: format!("e{}-{start}", episodes.len()),
                    kind,
                    start_ms: start,
                    end_ms: prev_ms,
                    inferred: true,
                });
            }
        }
        let kind = classify(s);
        match (current.take(), kind) {
            (None, Some(k)) => current = Some((k, s.now_ms, gap)),
            (Some((ck, start, inferred)), Some(k)) if k != ck => {
                episodes.push(OutageEpisode {
                    id: format!("e{}-{start}", episodes.len()),
                    kind: ck,
                    start_ms: start,
                    end_ms: Some(s.now_ms),
                    inferred,
                });
                current = Some((k, s.now_ms, false));
            }
            (Some((ck, start, inferred)), None) => {
                episodes.push(OutageEpisode {
                    id: format!("e{}-{start}", episodes.len()),
                    kind: ck,
                    start_ms: start,
                    end_ms: Some(s.now_ms),
                    inferred,
                });
            }
            (Some(keep), Some(k)) => current = Some((k, keep.1, keep.2)),
            (None, None) => {}
        }
        prev_ms = Some(s.now_ms);
    }
    if let Some((kind, start, inferred)) = current {
        episodes.push(OutageEpisode {
            id: format!("e{}-{start}", episodes.len()),
            kind,
            start_ms: start,
            end_ms: None,
            inferred,
        });
    }
    episodes
}

#[cfg(test)]
mod tests {
    use super::*;

    fn s(now: u64, ok: bool) -> OutageSample {
        OutageSample {
            now_ms: now,
            transport_none: false,
            validated: ok,
            captive_portal: false,
            signal_poor: false,
            foreground: true,
        }
    }

    #[test]
    fn loss_and_recovery_episode() {
        let samples = vec![s(0, true), s(1000, false), s(2000, false), s(3000, true)];
        let out = detect_episodes(&samples, 10_000);
        assert_eq!(out.len(), 1);
        assert_eq!(out[0].kind, "internet_loss");
        assert_eq!(out[0].start_ms, 1000);
        assert_eq!(out[0].end_ms, Some(3000));
        assert!(!out[0].inferred);
    }

    #[test]
    fn distinguishes_transport_captive_and_quality() {
        let mut a = s(0, false);
        a.transport_none = true;
        let mut b = s(1000, false);
        b.captive_portal = true;
        let mut c = s(2000, true);
        c.signal_poor = true;
        let out = detect_episodes(&[a, b, c], 10_000);
        assert_eq!(out.len(), 3);
        assert_eq!(out[0].kind, "transport_loss");
        assert_eq!(out[1].kind, "captive_portal");
        assert_eq!(out[2].kind, "quality_drop");
        assert_eq!(out[2].end_ms, None);
    }

    #[test]
    fn gap_is_marked_inferred() {
        let samples = vec![s(0, true), s(60_000, false), s(61_000, true)];
        let out = detect_episodes(&samples, 30_000);
        assert_eq!(out.len(), 1);
        assert!(out[0].inferred);
        assert_eq!(out[0].kind, "internet_loss");
    }
}
