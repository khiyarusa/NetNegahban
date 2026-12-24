#![allow(clippy::unwrap_used, clippy::expect_used, clippy::panic)]
use std::sync::Arc;
use std::time::Duration;

use nn_core::CancelFlag;
use nn_measure::ping::{ping_async, PingConfig, PingProgress, ProbeMethod};
use tokio::net::{TcpListener, UdpSocket};

async fn spawn_udp_echo(drop_every: u32, delay_ms: u64) -> u16 {
    let socket = UdpSocket::bind("127.0.0.1:0").await.unwrap();
    let port = socket.local_addr().unwrap().port();
    tokio::spawn(async move {
        let mut buf = [0u8; 512];
        let mut seq = 0u32;
        loop {
            let Ok((n, peer)) = socket.recv_from(&mut buf).await else {
                break;
            };
            seq += 1;
            if drop_every > 0 && seq.is_multiple_of(drop_every) {
                continue;
            }
            if delay_ms > 0 {
                tokio::time::sleep(Duration::from_millis(delay_ms)).await;
            }
            let _ = socket.send_to(&buf[..n], peer).await;
        }
    });
    port
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn udp_probe_measures_loss_and_jitter_within_bounds() {
    let port = spawn_udp_echo(4, 20).await;
    let config = PingConfig {
        target_label: "fixture".to_owned(),
        host: "127.0.0.1".to_owned(),
        port,
        count: 12,
        interval_ms: 200,
        timeout_ms: 500,
        prefer_udp: Some(true),
    };
    let progress = |_p: PingProgress| {};
    let result = ping_async(&config, &progress, Arc::new(CancelFlag::new()))
        .await
        .unwrap();
    eprintln!(
        "ping fixture: method={:?} sent={} recv={} loss_bp={} p50={:?} jitter={:?}",
        result.method,
        result.sent,
        result.received,
        result.loss_bp,
        result.p50_us,
        result.jitter_us
    );
    assert_eq!(result.method, ProbeMethod::UdpEcho);
    assert_eq!(result.sent, 12);
    assert_eq!(result.received, 9);
    assert_eq!(result.loss_bp, 2500);
    assert!(result.p50_us.unwrap() >= 18_000);
    assert!(result.jitter_us.unwrap() < 5_000.0);
    let _ = result.samples;
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn auto_method_falls_back_to_labelled_tcp_connect() {
    // UDP port is silent (bound but never replies), TCP listener accepts immediately.
    let silent_udp = UdpSocket::bind("127.0.0.1:0").await.unwrap();
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let tcp_port = listener.local_addr().unwrap().port();
    tokio::spawn(async move {
        loop {
            let Ok((_socket, _)) = listener.accept().await else {
                break;
            };
        }
    });
    // Use the same port for UDP/TCP: bind TCP on silent UDP port is not possible, so test
    // TCP fallback with prefer_udp=None against a TCP-only port (UDP connect succeeds but
    // recv times out / ICMP unreachable -> TCP).
    let config = PingConfig {
        target_label: "fixture-tcp".to_owned(),
        host: "127.0.0.1".to_owned(),
        port: tcp_port,
        count: 3,
        interval_ms: 200,
        timeout_ms: 500,
        prefer_udp: None,
    };
    let progress = |_p: PingProgress| {};
    let result = ping_async(&config, &progress, Arc::new(CancelFlag::new()))
        .await
        .unwrap();
    eprintln!(
        "tcp fallback: method={:?} recv={}",
        result.method, result.received
    );
    drop(silent_udp);
    assert_eq!(result.method, ProbeMethod::TcpConnect);
    assert_eq!(result.received, 3);
    assert_eq!(result.loss_bp, 0);
}
