//! Unit newtypes with checked constructors so MB vs Mb / ms vs s mix-ups fail to compile.

use std::fmt;

#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct Bytes(u64);

impl Bytes {
    #[must_use]
    pub const fn new(value: u64) -> Self {
        Self(value)
    }

    #[must_use]
    pub const fn from_mb(mb: u64) -> Option<Self> {
        match mb.checked_mul(1_000_000) {
            Some(v) => Some(Self(v)),
            None => None,
        }
    }

    #[must_use]
    pub const fn from_mib(mib: u64) -> Option<Self> {
        match mib.checked_mul(1_048_576) {
            Some(v) => Some(Self(v)),
            None => None,
        }
    }

    #[must_use]
    pub const fn as_u64(self) -> u64 {
        self.0
    }

    #[must_use]
    pub const fn checked_add(self, rhs: Self) -> Option<Self> {
        match self.0.checked_add(rhs.0) {
            Some(v) => Some(Self(v)),
            None => None,
        }
    }

    #[must_use]
    pub const fn saturating_add(self, rhs: Self) -> Self {
        Self(self.0.saturating_add(rhs.0))
    }
}

impl fmt::Display for Bytes {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "{}B", self.0)
    }
}

/// Integer bits per second (no float drift in storage).
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct BitsPerSecond(u64);

impl BitsPerSecond {
    #[must_use]
    pub const fn new(value: u64) -> Self {
        Self(value)
    }

    #[must_use]
    pub const fn from_bytes_per_sec(bytes_per_sec: u64) -> Self {
        Self(bytes_per_sec.saturating_mul(8))
    }

    #[must_use]
    pub const fn as_u64(self) -> u64 {
        self.0
    }

    #[must_use]
    pub fn as_mbps(self) -> f64 {
        self.0 as f64 / 1_000_000.0
    }
}

/// Milliseconds (display unit). Storage of latency uses `Micros`.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct Millis(u64);

impl Millis {
    #[must_use]
    pub const fn new(value: u64) -> Self {
        Self(value)
    }

    #[must_use]
    pub const fn as_u64(self) -> u64 {
        self.0
    }
}

/// Microseconds — canonical latency storage.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct Micros(u64);

impl Micros {
    #[must_use]
    pub const fn new(value: u64) -> Self {
        Self(value)
    }

    #[must_use]
    pub const fn from_millis(ms: u64) -> Self {
        Self(ms.saturating_mul(1000))
    }

    #[must_use]
    pub const fn as_u64(self) -> u64 {
        self.0
    }

    #[must_use]
    pub fn as_millis_f64(self) -> f64 {
        self.0 as f64 / 1000.0
    }
}

/// Basis points 0..=10_000 (percent * 100). Avoids float equality traps.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct Percent(u16);

impl Percent {
    pub const MAX_BP: u16 = 10_000;

    #[must_use]
    pub const fn from_basis_points(bp: u16) -> Option<Self> {
        if bp <= Self::MAX_BP {
            Some(Self(bp))
        } else {
            None
        }
    }

    #[must_use]
    pub const fn basis_points(self) -> u16 {
        self.0
    }

    #[must_use]
    pub fn as_fraction(self) -> f64 {
        f64::from(self.0) / f64::from(Self::MAX_BP)
    }
}

/// UTC epoch milliseconds. Jalali is display-only conversion.
#[derive(Debug, Clone, Copy, PartialEq, Eq, PartialOrd, Ord, Hash, Default)]
pub struct TimestampMs(i64);

impl TimestampMs {
    #[must_use]
    pub const fn new(value: i64) -> Self {
        Self(value)
    }

    #[must_use]
    pub const fn as_i64(self) -> i64 {
        self.0
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn mb_to_mbit_exactness() {
        // 1 megabyte = 8 megabits exactly at decimal SI units.
        let b = Bytes::from_mb(1).unwrap();
        assert_eq!(b.as_u64(), 1_000_000);
        let bps = BitsPerSecond::from_bytes_per_sec(b.as_u64());
        assert_eq!(bps.as_u64(), 8_000_000);
        assert!((bps.as_mbps() - 8.0).abs() < f64::EPSILON);
    }

    #[test]
    fn checked_arithmetic_overflow_returns_none() {
        assert!(Bytes::new(u64::MAX).checked_add(Bytes::new(1)).is_none());
        assert!(Bytes::from_mb(u64::MAX).is_none());
        assert_eq!(
            Bytes::new(u64::MAX).saturating_add(Bytes::new(5)),
            Bytes::new(u64::MAX)
        );
    }

    #[test]
    fn percent_bounds() {
        assert!(Percent::from_basis_points(10_000).is_some());
        assert!(Percent::from_basis_points(10_001).is_none());
        assert_eq!(
            Percent::from_basis_points(2500).unwrap().as_fraction(),
            0.25
        );
    }

    #[test]
    fn latency_units() {
        let m = Micros::from_millis(25);
        assert_eq!(m.as_u64(), 25_000);
        assert!((m.as_millis_f64() - 25.0).abs() < f64::EPSILON);
        assert_eq!(Millis::new(1).as_u64(), 1);
    }
}
