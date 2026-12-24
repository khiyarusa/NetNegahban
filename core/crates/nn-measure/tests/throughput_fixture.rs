#![allow(clippy::unwrap_used, clippy::expect_used, clippy::panic)]
use std::sync::Arc;
use std::time::{Duration, Instant};

use nn_core::CancelFlag;
use nn_measure::http::Endpoint;
use nn_measure::throughput::{download_async, DownloadConfig, ProgressUpdate};
use nn_measure::SpeedMode;
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::TcpListener;

async fn spawn_shaped_server(
    chunk_bytes: usize,
    delay_ms: u64,
) -> (u16, tokio::task::JoinHandle<()>) {
    let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
    let port = listener.local_addr().unwrap().port();
    let handle = tokio::spawn(async move {
        loop {
            let Ok((mut socket, _)) = listener.accept().await else {
                break;
            };
            tokio::spawn(async move {
                let mut request = Vec::with_capacity(1024);
                let mut byte = [0u8; 1];
                while request.len() < 2048 {
                    match socket.read(&mut byte).await {
                        Ok(0) => return,
                        Ok(_) => {
                            request.push(byte[0]);
                            if request.len() >= 4 && &request[request.len() - 4..] == b"\r\n\r\n" {
                                break;
                            }
                        }
                        Err(_) => return,
                    }
                }
                let headers = b"HTTP/1.1 200 OK\r\nContent-Type: application/octet-stream\r\nContent-Length: 100000000\r\nConnection: close\r\n\r\n";
                if socket.write_all(headers).await.is_err() {
                    return;
                }
                let chunk = vec![0x5Au8; chunk_bytes];
                for _ in 0..6000 {
                    if socket.write_all(&chunk).await.is_err() {
                        return;
                    }
                    if delay_ms > 0 {
                        tokio::time::sleep(Duration::from_millis(delay_ms)).await;
                    }
                }
            });
        }
    });
    (port, handle)
}

fn fixture_endpoint(port: u16) -> Endpoint {
    Endpoint {
        server_id: "fixture".to_owned(),
        name_key: "server.fixture".to_owned(),
        city: "Local fixture".to_owned(),
        host: "127.0.0.1".to_owned(),
        port,
        tls: false,
        download_path: "/down".to_owned(),
        upload_path: "/up".to_owned(),
    }
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn shaped_download_rate_is_within_tolerance_and_cap_respected() {
    let chunk = 16 * 1024;
    let delay_ms = 25;
    let (port, _server) = spawn_shaped_server(chunk, delay_ms).await;
    let endpoint = fixture_endpoint(port);
    let config = DownloadConfig {
        mode: SpeedMode::LowData,
        server_id: "cloudflare".to_owned(),
        max_connections: 4,
        phase_timeout_ms: 8_000,
    };
    let progress = |_u: ProgressUpdate| {};
    let result = download_async(&endpoint, &config, &progress, Arc::new(CancelFlag::new()))
        .await
        .unwrap();

    assert!(result.bytes_used <= SpeedMode::LowData.data_cap_bytes());
    assert!(
        result.bytes_used >= 4_000_000,
        "bytes {}",
        result.bytes_used
    );
    assert!(result.samples >= 4);
    let per_conn_bps = (chunk as f64 * 8.0) / (delay_ms as f64 / 1000.0);
    let expected = per_conn_bps * 4.0;
    let ratio = result.download_bps as f64 / expected;
    eprintln!(
        "fixture download: measured={}bps expected≈{}bps ratio={:.2} samples={} bytes={}",
        result.download_bps, expected, ratio, result.samples, result.bytes_used
    );
    assert!(
        (0.55..=1.45).contains(&ratio),
        "measured {} vs shaped {} (ratio {:.2})",
        result.download_bps,
        expected,
        ratio
    );
}

#[tokio::test(flavor = "multi_thread", worker_threads = 2)]
async fn cancel_returns_promptly_with_partial_snapshot() {
    let (port, _server) = spawn_shaped_server(4096, 50).await;
    let endpoint = fixture_endpoint(port);
    let config = DownloadConfig {
        mode: SpeedMode::Full,
        server_id: "cloudflare".to_owned(),
        max_connections: 4,
        phase_timeout_ms: 30_000,
    };
    let cancel = Arc::new(CancelFlag::new());
    let cancel_for_task = Arc::clone(&cancel);
    let saw_partial = Arc::new(std::sync::atomic::AtomicBool::new(false));
    let saw_partial_task = Arc::clone(&saw_partial);
    let handle = tokio::spawn(async move {
        let progress = move |u: ProgressUpdate| {
            if u.partial_bps.is_some() {
                saw_partial_task.store(true, std::sync::atomic::Ordering::SeqCst);
            }
        };
        let result = download_async(&endpoint, &config, &progress, cancel_for_task).await;
        eprintln!(
            "cancel result: {:?}",
            result.as_ref().err().map(|e| e.numeric_code())
        );
        result
    });
    tokio::time::sleep(Duration::from_millis(400)).await;
    let cancel_at = Instant::now();
    cancel.cancel();
    let result = handle.await.unwrap();
    let latency = cancel_at.elapsed();
    assert!(result.is_err());
    assert_eq!(result.unwrap_err().numeric_code(), 1000);
    assert!(
        latency <= Duration::from_millis(350),
        "cancel latency {:?}",
        latency
    );
    assert!(saw_partial.load(std::sync::atomic::Ordering::SeqCst));
}
