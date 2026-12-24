//! Battery-safe guardian sampling policy (stage 21).
//!
//! Pure local-check scheduling only. Background speed/ping/DNS probes are always
//! forbidden by this policy (`network_probe_budget_bytes == 0`). Android owns
//! lifecycle, notifications and storage; this module owns intervals and caps.

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MonitorTransport {
    Wifi,
    Mobile,
    Ethernet,
    None,
    Unknown,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MonitorMode {
    Saver,
    Normal,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct MonitorPolicyInput {
    pub screen_on: bool,
    pub charging: bool,
    pub battery_saver: bool,
    pub low_battery: bool,
    pub weak_phone: bool,
    pub roaming: bool,
    pub transport: MonitorTransport,
    pub mode: MonitorMode,
    pub quiet_start_hour: u8,
    pub quiet_end_hour: u8,
    pub now_hour: u8,
    pub samples_today: u32,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct MonitorPolicy {
    pub next_check_ms: u64,
    pub max_local_samples_per_day: u32,
    pub local_sample_allowed: bool,
    pub network_probe_budget_bytes: u64,
    pub alerts_paused: bool,
}

const MINUTE_MS: u64 = 60_000;
const MAX_DELAY_MS: u64 = 6 * 60 * MINUTE_MS;

fn in_window(hour: u8, start: u8, end: u8) -> bool {
    if start == end {
        return false;
    }
    if start < end {
        hour >= start && hour < end
    } else {
        hour >= start || hour < end
    }
}

/// Compute the next local-only check. Intervals are deliberately coarse: network
/// callbacks provide fresh connection events between checks without polling radios.
#[must_use]
pub fn monitor_policy(input: MonitorPolicyInput) -> MonitorPolicy {
    let quiet = in_window(
        input.now_hour.min(23),
        input.quiet_start_hour.min(23),
        input.quiet_end_hour.min(23),
    );
    let mut delay_minutes: u64 = match (input.mode, input.screen_on) {
        (MonitorMode::Normal, true) => 5,
        (MonitorMode::Normal, false) => 15,
        (MonitorMode::Saver, true) => 15,
        (MonitorMode::Saver, false) => 30,
    };
    if input.weak_phone {
        delay_minutes = delay_minutes.saturating_mul(2);
    }
    if input.charging && !input.battery_saver && !input.low_battery {
        delay_minutes = (delay_minutes / 2).max(5);
    }
    if input.battery_saver || input.low_battery {
        delay_minutes = delay_minutes.max(60);
    }
    if input.roaming {
        delay_minutes = delay_minutes.max(30);
    }
    if quiet {
        delay_minutes = delay_minutes.max(30);
    }
    if input.transport == MonitorTransport::None {
        // No connectivity work is useful until Android emits a network callback.
        delay_minutes = delay_minutes.max(60);
    }

    let base_cap = match input.mode {
        MonitorMode::Normal => 288,
        MonitorMode::Saver => 96,
    };
    let max_local_samples_per_day = if input.weak_phone {
        base_cap / 2
    } else {
        base_cap
    };
    let local_sample_allowed = input.samples_today < max_local_samples_per_day;
    let next_check_ms = if local_sample_allowed {
        (delay_minutes * MINUTE_MS).min(MAX_DELAY_MS)
    } else {
        MAX_DELAY_MS
    };

    MonitorPolicy {
        next_check_ms,
        max_local_samples_per_day,
        local_sample_allowed,
        network_probe_budget_bytes: 0,
        alerts_paused: quiet || input.battery_saver || input.low_battery,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use proptest::prelude::*;

    fn base() -> MonitorPolicyInput {
        MonitorPolicyInput {
            screen_on: true,
            charging: false,
            battery_saver: false,
            low_battery: false,
            weak_phone: false,
            roaming: false,
            transport: MonitorTransport::Wifi,
            mode: MonitorMode::Normal,
            quiet_start_hour: 23,
            quiet_end_hour: 7,
            now_hour: 12,
            samples_today: 0,
        }
    }

    #[test]
    fn intervals_adapt_and_local_cap_is_enforced() {
        assert_eq!(monitor_policy(base()).next_check_ms, 5 * MINUTE_MS);
        let off = monitor_policy(MonitorPolicyInput {
            screen_on: false,
            ..base()
        });
        assert_eq!(off.next_check_ms, 15 * MINUTE_MS);
        let saver = monitor_policy(MonitorPolicyInput {
            battery_saver: true,
            ..base()
        });
        assert_eq!(saver.next_check_ms, 60 * MINUTE_MS);
        assert!(saver.alerts_paused);
        let capped = monitor_policy(MonitorPolicyInput {
            samples_today: 288,
            ..base()
        });
        assert!(!capped.local_sample_allowed);
        assert_eq!(capped.next_check_ms, MAX_DELAY_MS);
    }

    #[test]
    fn adaptation_sequence_covers_charging_weak_roaming_and_transport() {
        let charging = monitor_policy(MonitorPolicyInput {
            charging: true,
            ..base()
        });
        assert_eq!(charging.next_check_ms, 5 * MINUTE_MS);

        let weak = monitor_policy(MonitorPolicyInput {
            weak_phone: true,
            screen_on: false,
            ..base()
        });
        assert_eq!(weak.next_check_ms, 30 * MINUTE_MS);
        assert_eq!(weak.max_local_samples_per_day, 144);

        let roaming = monitor_policy(MonitorPolicyInput {
            roaming: true,
            ..base()
        });
        assert_eq!(roaming.next_check_ms, 30 * MINUTE_MS);

        let offline = monitor_policy(MonitorPolicyInput {
            transport: MonitorTransport::None,
            ..base()
        });
        assert_eq!(offline.next_check_ms, 60 * MINUTE_MS);
        assert!(!offline.alerts_paused);

        let saver = monitor_policy(MonitorPolicyInput {
            mode: MonitorMode::Saver,
            screen_on: false,
            ..base()
        });
        assert_eq!(saver.next_check_ms, 30 * MINUTE_MS);
        assert_eq!(saver.max_local_samples_per_day, 96);
    }

    #[test]
    fn quiet_hours_cross_midnight_without_disabling_local_monitoring() {
        for hour in [23, 0, 6] {
            let policy = monitor_policy(MonitorPolicyInput {
                now_hour: hour,
                ..base()
            });
            assert!(policy.alerts_paused);
            assert!(policy.local_sample_allowed);
            assert_eq!(policy.next_check_ms, 30 * MINUTE_MS);
        }
        assert!(
            !monitor_policy(MonitorPolicyInput {
                now_hour: 7,
                ..base()
            })
            .alerts_paused
        );
    }

    proptest! {
        #[test]
        fn budgets_and_quiet_hours_hold_for_every_input(
            screen_on in any::<bool>(),
            charging in any::<bool>(),
            battery_saver in any::<bool>(),
            low_battery in any::<bool>(),
            weak_phone in any::<bool>(),
            roaming in any::<bool>(),
            mode in 0u8..2,
            start in 0u8..24,
            end in 0u8..24,
            now in 0u8..24,
            samples in 0u32..1000,
        ) {
            let input = MonitorPolicyInput {
                screen_on,
                charging,
                battery_saver,
                low_battery,
                weak_phone,
                roaming,
                transport: MonitorTransport::Wifi,
                mode: if mode == 0 { MonitorMode::Saver } else { MonitorMode::Normal },
                quiet_start_hour: start,
                quiet_end_hour: end,
                now_hour: now,
                samples_today: samples,
            };
            let out = monitor_policy(input);
            prop_assert_eq!(out.network_probe_budget_bytes, 0);
            prop_assert!(out.next_check_ms >= 5 * MINUTE_MS);
            prop_assert!(out.next_check_ms <= MAX_DELAY_MS);
            prop_assert!(out.max_local_samples_per_day <= 288);
            prop_assert_eq!(out.local_sample_allowed, samples < out.max_local_samples_per_day);
            prop_assert_eq!(out.alerts_paused, in_window(now, start, end) || battery_saver || low_battery);
        }
    }
}
