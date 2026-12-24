//! Injected clock and RNG. Pure logic never reads `SystemTime`/`Instant`/thread RNG.

/// Monotonic time for durations/intervals, wall clock only for timestamps.
pub trait Clock: Send + Sync {
    fn mono_micros(&self) -> u64;
    fn unix_ms(&self) -> i64;
}

/// Deterministic test clock.
#[derive(Debug)]
pub struct FakeClock {
    mono: std::sync::atomic::AtomicU64,
    wall: std::sync::atomic::AtomicI64,
}

impl FakeClock {
    #[must_use]
    pub fn new(mono_micros: u64, unix_ms: i64) -> Self {
        Self {
            mono: std::sync::atomic::AtomicU64::new(mono_micros),
            wall: std::sync::atomic::AtomicI64::new(unix_ms),
        }
    }

    pub fn advance_micros(&self, delta: u64) {
        self.mono
            .fetch_add(delta, std::sync::atomic::Ordering::SeqCst);
    }

    pub fn advance_ms(&self, delta: i64) {
        self.wall
            .fetch_add(delta, std::sync::atomic::Ordering::SeqCst);
        if delta > 0 {
            self.mono.fetch_add(
                delta.unsigned_abs() * 1000,
                std::sync::atomic::Ordering::SeqCst,
            );
        }
    }
}

impl Clock for FakeClock {
    fn mono_micros(&self) -> u64 {
        self.mono.load(std::sync::atomic::Ordering::SeqCst)
    }

    fn unix_ms(&self) -> i64 {
        self.wall.load(std::sync::atomic::Ordering::SeqCst)
    }
}

/// RNG trait for deterministic probing/backoff jitter.
pub trait Rng: Send + Sync {
    fn next_u64(&self) -> u64;
}

/// SplitMix64 deterministic RNG; `Mutex` only for state, tiny critical section.
#[derive(Debug)]
pub struct FakeRng {
    state: std::sync::Mutex<u64>,
}

impl FakeRng {
    #[must_use]
    pub fn new(seed: u64) -> Self {
        Self {
            state: std::sync::Mutex::new(seed),
        }
    }
}

impl Rng for FakeRng {
    fn next_u64(&self) -> u64 {
        let Ok(mut guard) = self.state.lock() else {
            return 0;
        };
        let mut z = guard.wrapping_add(0x9E37_79B9_7F4A_7C15);
        *guard = z;
        z = (z ^ (z >> 30)).wrapping_mul(0xBF58_476D_1CE4_E5B9);
        z = (z ^ (z >> 27)).wrapping_mul(0x94D0_49BB_1331_11EB);
        z ^ (z >> 31)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn fake_clock_is_deterministic() {
        let c = FakeClock::new(1_000, 1_700_000_000_000);
        assert_eq!(c.mono_micros(), 1_000);
        c.advance_micros(500);
        assert_eq!(c.mono_micros(), 1_500);
        c.advance_ms(10);
        assert_eq!(c.unix_ms(), 1_700_000_000_010);
        assert_eq!(c.mono_micros(), 11_500);
    }

    #[test]
    fn fake_rng_is_reproducible() {
        let a = FakeRng::new(42);
        let b = FakeRng::new(42);
        for _ in 0..10 {
            assert_eq!(a.next_u64(), b.next_u64());
        }
    }
}
