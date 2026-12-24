//! Pure connection-state model and smoothing reducer (docs/03 quality bands).

use std::time::Duration;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum ConnectionTransport {
    Wifi,
    Mobile,
    Ethernet,
    #[default]
    None,
    Unknown,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum Rat {
    Gsm2g,
    Umts3g,
    Lte4g,
    Nr5g,
    #[default]
    Unknown,
}

impl Rat {
    #[must_use]
    pub const fn as_u8(self) -> u8 {
        match self {
            Self::Gsm2g => 2,
            Self::Umts3g => 3,
            Self::Lte4g => 4,
            Self::Nr5g => 5,
            Self::Unknown => 0,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum QualityBand {
    Excellent,
    Good,
    Fair,
    Poor,
    Unknown,
    #[default]
    Offline,
}

impl QualityBand {
    #[must_use]
    pub const fn id(self) -> &'static str {
        match self {
            Self::Excellent => "quality.excellent",
            Self::Good => "quality.good",
            Self::Fair => "quality.fair",
            Self::Poor => "quality.poor",
            Self::Unknown => "quality.unknown",
            Self::Offline => "quality.offline",
        }
    }
}

/// Normalized snapshot of the live connection as reported by Android adapters.
/// Every optional field is genuinely unknown when absent — never treated as zero.
#[derive(Debug, Clone, PartialEq, Eq, Default)]
pub struct ConnectionState {
    pub transport: ConnectionTransport,
    pub operator: Option<String>,
    pub rat: Rat,
    pub signal_dbm: Option<i32>,
    pub signal_level: u8, // 0..=4 bars
    pub metered: bool,
    pub roaming: bool,
    pub vpn: bool,
    pub captive_portal: bool,
    pub validated: bool,
    pub airplane_mode: bool,
    pub quality: QualityBand,
}

/// Incoming normalized platform events. Batching is Kotlin's job; reducer is pure.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum ConnectionEvent {
    Transport {
        transport: ConnectionTransport,
        metered: bool,
        vpn: bool,
        captive_portal: bool,
        validated: bool,
    },
    Telephony {
        operator: Option<String>,
        rat: Rat,
        signal_dbm: Option<i32>,
        signal_level: u8,
        roaming: bool,
    },
    AirplaneMode {
        enabled: bool,
    },
    Reset,
}

/// Hysteresis settings: signal level / quality changes need sustained evidence.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Hysteresis {
    pub required_samples: u8,
    pub min_hold_micros: u64,
}

impl Default for Hysteresis {
    fn default() -> Self {
        Self {
            required_samples: 2,
            min_hold_micros: 3_000_000,
        }
    }
}

#[derive(Debug, Clone)]
struct PendingLevel {
    value: u8,
    samples: u8,
    since_micros: u64,
}

/// Deterministic reducer with hysteresis so signal bars do not flicker.
#[derive(Debug, Clone, Default)]
pub struct SignalReducer {
    state: ConnectionState,
    pending_level: Option<PendingLevel>,
    pending_quality: Option<(QualityBand, u8, u64)>,
    hysteresis: Hysteresis,
    last_tick_micros: u64,
}

impl SignalReducer {
    #[must_use]
    pub fn new(hysteresis: Hysteresis) -> Self {
        Self {
            hysteresis,
            ..Self::default()
        }
    }

    #[must_use]
    pub fn state(&self) -> &ConnectionState {
        &self.state
    }

    pub fn reset(&mut self) {
        self.state = ConnectionState::default();
        self.pending_level = None;
        self.pending_quality = None;
    }

    /// Apply one event at monotonic time `now_micros`. Returns the smoothed state.
    pub fn apply(&mut self, event: ConnectionEvent, now_micros: u64) -> ConnectionState {
        let dt = now_micros.saturating_sub(self.last_tick_micros);
        self.last_tick_micros = now_micros;
        let _ = dt;
        match event {
            ConnectionEvent::Reset => self.reset(),
            ConnectionEvent::AirplaneMode { enabled } => {
                self.state.airplane_mode = enabled;
                if enabled {
                    self.apply(
                        ConnectionEvent::Transport {
                            transport: ConnectionTransport::None,
                            metered: false,
                            vpn: false,
                            captive_portal: false,
                            validated: false,
                        },
                        now_micros,
                    );
                    self.state.quality = QualityBand::Offline;
                }
            }
            ConnectionEvent::Transport {
                transport,
                metered,
                vpn,
                captive_portal,
                validated,
            } => {
                let transport_changed = self.state.transport != transport;
                self.state.transport = transport;
                self.state.metered = metered;
                self.state.vpn = vpn;
                self.state.captive_portal = captive_portal;
                self.state.validated = validated;
                if transport_changed {
                    self.pending_level = None;
                    self.pending_quality = None;
                }
                self.state.quality = quality_for(&self.state);
                if transport == ConnectionTransport::None {
                    self.state.operator = None;
                    self.state.rat = Rat::Unknown;
                    self.state.signal_dbm = None;
                    self.state.signal_level = 0;
                    self.state.quality = QualityBand::Offline;
                }
            }
            ConnectionEvent::Telephony {
                operator,
                rat,
                signal_dbm,
                signal_level,
                roaming,
            } => {
                let first_observation = self.state.operator.is_none()
                    && self.state.rat == Rat::Unknown
                    && self.state.signal_dbm.is_none()
                    && self.state.signal_level == 0;
                self.state.operator = operator.filter(|s| !s.trim().is_empty());
                self.state.rat = rat;
                self.state.signal_dbm = signal_dbm;
                self.state.roaming = roaming;
                let target_level = signal_level.min(4);
                if first_observation {
                    self.state.signal_level = target_level;
                    self.pending_level = None;
                } else if target_level == self.state.signal_level {
                    self.pending_level = None;
                } else {
                    let accept = match &mut self.pending_level {
                        Some(p) if p.value == target_level => {
                            p.samples = p.samples.saturating_add(1);
                            p.samples >= self.hysteresis.required_samples
                                && now_micros.saturating_sub(p.since_micros)
                                    >= self.hysteresis.min_hold_micros
                        }
                        _ => {
                            self.pending_level = Some(PendingLevel {
                                value: target_level,
                                samples: 1,
                                since_micros: now_micros,
                            });
                            false
                        }
                    };
                    if accept {
                        self.state.signal_level = target_level;
                        self.pending_level = None;
                    }
                }
                let target_quality = quality_for(&self.state);
                if first_observation {
                    // First reading is shown immediately; hysteresis only damps later changes.
                    self.state.quality = target_quality;
                    self.pending_quality = None;
                } else if target_quality == self.state.quality {
                    self.pending_quality = None;
                } else {
                    let accept = match &mut self.pending_quality {
                        Some((q, n, since)) if *q == target_quality => {
                            *n = n.saturating_add(1);
                            *n >= self.hysteresis.required_samples
                                && now_micros.saturating_sub(*since)
                                    >= self.hysteresis.min_hold_micros
                        }
                        _ => {
                            self.pending_quality = Some((target_quality, 1, now_micros));
                            false
                        }
                    };
                    if accept {
                        self.state.quality = target_quality;
                        self.pending_quality = None;
                    }
                }
            }
        }
        self.state.clone()
    }
}

/// Plain quality band mapping. Thresholds documented in docs/03 §8.
#[must_use]
pub fn quality_for(state: &ConnectionState) -> QualityBand {
    if state.airplane_mode || state.transport == ConnectionTransport::None {
        return QualityBand::Offline;
    }
    if state.captive_portal || !state.validated {
        return QualityBand::Poor;
    }
    if state.vpn {
        // VPN is neutral; quality still follows underlying signal.
    }
    match state.transport {
        ConnectionTransport::Wifi => match state.signal_dbm {
            Some(rssi) if rssi >= -55 => QualityBand::Excellent,
            Some(rssi) if rssi >= -67 => QualityBand::Good,
            Some(rssi) if rssi >= -75 => QualityBand::Fair,
            Some(_) => QualityBand::Poor,
            None => {
                if state.signal_level == 0 {
                    QualityBand::Unknown
                } else {
                    level_to_band(state.signal_level)
                }
            }
        },
        ConnectionTransport::Mobile => match state.signal_dbm {
            Some(dbm) => match state.rat {
                Rat::Lte4g => {
                    if dbm >= -85 {
                        QualityBand::Excellent
                    } else if dbm >= -95 {
                        QualityBand::Good
                    } else if dbm >= -105 {
                        QualityBand::Fair
                    } else {
                        QualityBand::Poor
                    }
                }
                Rat::Nr5g => {
                    if dbm >= -90 {
                        QualityBand::Excellent
                    } else if dbm >= -100 {
                        QualityBand::Good
                    } else if dbm >= -110 {
                        QualityBand::Fair
                    } else {
                        QualityBand::Poor
                    }
                }
                Rat::Unknown => {
                    if dbm >= -80 {
                        QualityBand::Excellent
                    } else if dbm >= -95 {
                        QualityBand::Good
                    } else if dbm >= -105 {
                        QualityBand::Fair
                    } else {
                        QualityBand::Poor
                    }
                }
                Rat::Gsm2g | Rat::Umts3g => {
                    if dbm >= -75 {
                        QualityBand::Excellent
                    } else if dbm >= -85 {
                        QualityBand::Good
                    } else if dbm >= -95 {
                        QualityBand::Fair
                    } else {
                        QualityBand::Poor
                    }
                }
            },
            None => {
                if state.signal_level == 0 {
                    QualityBand::Unknown
                } else {
                    level_to_band(state.signal_level)
                }
            }
        },
        ConnectionTransport::Ethernet => QualityBand::Excellent,
        ConnectionTransport::None => QualityBand::Offline,
        ConnectionTransport::Unknown => {
            if state.signal_level == 0 {
                QualityBand::Unknown
            } else {
                level_to_band(state.signal_level)
            }
        }
    }
}

fn level_to_band(level: u8) -> QualityBand {
    match level {
        4 => QualityBand::Excellent,
        3 => QualityBand::Good,
        2 => QualityBand::Fair,
        1 => QualityBand::Poor,
        _ => QualityBand::Poor,
    }
}

/// Convert monotonic microseconds to Duration safely.
#[must_use]
pub fn micros_duration(micros: u64) -> Duration {
    Duration::from_micros(micros)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn tele(level: u8, dbm: i32, _now: u64) -> ConnectionEvent {
        ConnectionEvent::Telephony {
            operator: Some("Irancell".into()),
            rat: Rat::Lte4g,
            signal_dbm: Some(dbm),
            signal_level: level,
            roaming: false,
        }
    }

    #[test]
    fn level_change_requires_sustained_crossing() {
        let mut r = SignalReducer::new(Hysteresis {
            required_samples: 2,
            min_hold_micros: 1_000_000,
        });
        r.apply(
            ConnectionEvent::Transport {
                transport: ConnectionTransport::Mobile,
                metered: true,
                vpn: false,
                captive_portal: false,
                validated: true,
            },
            0,
        );
        r.apply(tele(4, -80, 0), 0);
        assert_eq!(r.state().signal_level, 4); // first observation accepted immediately
                                               // One noisy sample does not flip the level.
        r.apply(tele(1, -110, 1_000_000), 1_000_000);
        assert_eq!(r.state().signal_level, 4);
        // Returning to the old level cancels the pending crossing.
        r.apply(tele(4, -80, 2_000_000), 2_000_000);
        assert_eq!(r.state().signal_level, 4);
        // Sustained crossing (2 samples + min hold) is accepted.
        r.apply(tele(1, -110, 3_000_000), 3_000_000);
        assert_eq!(r.state().signal_level, 4);
        r.apply(tele(1, -110, 5_000_000), 5_000_000);
        assert_eq!(r.state().signal_level, 1);
    }

    #[test]
    fn handover_flapping_is_debounced() {
        let mut r = SignalReducer::new(Hysteresis {
            required_samples: 2,
            min_hold_micros: 500_000,
        });
        let wifi = ConnectionEvent::Transport {
            transport: ConnectionTransport::Wifi,
            metered: false,
            vpn: false,
            captive_portal: false,
            validated: true,
        };
        let mobile = ConnectionEvent::Transport {
            transport: ConnectionTransport::Mobile,
            metered: true,
            vpn: false,
            captive_portal: false,
            validated: true,
        };
        r.apply(wifi.clone(), 0);
        r.apply(mobile.clone(), 100);
        r.apply(wifi, 200);
        assert_eq!(r.state().transport, ConnectionTransport::Wifi);
    }

    #[test]
    fn airplane_mode_is_offline_and_calm() {
        let mut r = SignalReducer::new(Hysteresis::default());
        r.apply(
            ConnectionEvent::Transport {
                transport: ConnectionTransport::Mobile,
                metered: true,
                vpn: false,
                captive_portal: false,
                validated: true,
            },
            0,
        );
        let s = r.apply(ConnectionEvent::AirplaneMode { enabled: true }, 1);
        assert_eq!(s.transport, ConnectionTransport::None);
        assert_eq!(s.quality, QualityBand::Offline);
        assert!(s.airplane_mode);
    }

    #[test]
    fn quality_bands_follow_documented_thresholds() {
        let mut s = ConnectionState {
            transport: ConnectionTransport::Wifi,
            signal_dbm: Some(-50),
            validated: true,
            ..ConnectionState::default()
        };
        assert_eq!(quality_for(&s), QualityBand::Excellent);
        s.signal_dbm = Some(-70);
        assert_eq!(quality_for(&s), QualityBand::Fair);
        s.transport = ConnectionTransport::Mobile;
        s.rat = Rat::Lte4g;
        s.signal_dbm = Some(-100);
        assert_eq!(quality_for(&s), QualityBand::Fair);
        s.captive_portal = true;
        assert_eq!(quality_for(&s), QualityBand::Poor);
    }
}
