#![cfg_attr(test, allow(clippy::unwrap_used, clippy::expect_used, clippy::panic))]
//! `nn-core` — NetNegahban pure domain crate.
//!
//! Owns: units (`Bytes`, `BitsPerSecond`, `Millis`, `Micros`, `Percent`), the single
//! error taxonomy (`CoreError` + stable numeric `ErrorCode`), injected clock/RNG traits,
//! and pure deterministic reducers/interpreters (connection, signal, Wi-Fi, outage,
//! monitor policy, export shaping in later stages).
//!
//! Must never contain: sockets, threads, files, Android/JNI types, Persian/UI strings,
//! or `SystemTime`/`Instant` reads inside pure logic. Rust returns stable ids/codes;
//! Kotlin localizes them.

pub mod cancellation;
pub mod clock;
pub mod connection;
pub mod error;
pub mod export;
pub mod types;

pub use cancellation::CancelFlag;
pub use clock::{Clock, FakeClock, FakeRng, Rng};
pub use connection::{
    ConnectionEvent, ConnectionState, ConnectionTransport, QualityBand, Rat, SignalReducer,
};
pub use error::{CoreError, ErrorCode, PermissionKind, Phase};
pub use types::{BitsPerSecond, Bytes, Micros, Millis, Percent, TimestampMs};
pub mod monitor_policy;
pub mod outage;
pub mod signal;
pub mod wifi;
