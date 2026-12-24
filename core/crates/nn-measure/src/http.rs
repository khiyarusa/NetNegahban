//! Minimal HTTP/1.1 client for test endpoints (GET download / POST upload).
//! TLS uses rustls with webpki roots; certificate errors are honest failures, never bypassed.

use std::sync::{Arc, OnceLock};
use std::time::Duration;

use nn_core::{CancelFlag, CoreError, Phase};
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::TcpStream;
use tokio_rustls::rustls::pki_types::ServerName;
use tokio_rustls::rustls::{ClientConfig, RootCertStore};
use tokio_rustls::TlsConnector;

const CONNECT_TIMEOUT: Duration = Duration::from_secs(5);
const CANCEL_POLL_MS: u64 = 50;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Endpoint {
    pub server_id: String,
    pub name_key: String,
    pub city: String,
    pub host: String,
    pub port: u16,
    pub tls: bool,
    /// Path template; `{bytes}` is replaced with requested byte count when present.
    pub download_path: String,
    pub upload_path: String,
}

pub enum HttpStream {
    Plain(TcpStream),
    Tls(Box<tokio_rustls::client::TlsStream<TcpStream>>),
}

impl HttpStream {
    async fn read_some(&mut self, buf: &mut [u8]) -> Result<usize, CoreError> {
        let result = match self {
            Self::Plain(stream) => stream.read(buf).await,
            Self::Tls(stream) => stream.read(buf).await,
        };
        result.map_err(|e| map_io(&e))
    }

    async fn write_all(&mut self, data: &[u8]) -> Result<(), CoreError> {
        let result = match self {
            Self::Plain(stream) => stream.write_all(data).await,
            Self::Tls(stream) => stream.write_all(data).await,
        };
        result.map_err(|e| map_io(&e))
    }

    async fn flush(&mut self) -> Result<(), CoreError> {
        let result = match self {
            Self::Plain(stream) => stream.flush().await,
            Self::Tls(stream) => stream.flush().await,
        };
        result.map_err(|e| map_io(&e))
    }
}

fn map_io(error: &std::io::Error) -> CoreError {
    match error.kind() {
        std::io::ErrorKind::TimedOut => CoreError::Timeout {
            phase: Phase::Download,
        },
        _ => CoreError::ServerUnreachable {
            server: "test endpoint".to_owned(),
        },
    }
}

#[allow(deprecated)]
fn tls_config() -> Arc<ClientConfig> {
    static CONFIG: OnceLock<Arc<ClientConfig>> = OnceLock::new();
    CONFIG
        .get_or_init(|| {
            let _ = tokio_rustls::rustls::crypto::ring::default_provider().install_default();
            let mut roots = RootCertStore::empty();
            roots.extend(webpki_roots::TLS_SERVER_ROOTS.iter().cloned());
            let config = ClientConfig::builder()
                .with_root_certificates(roots)
                .with_no_client_auth();
            Arc::new(config)
        })
        .clone()
}

/// Wait until cancelled or `fut` completes. Returns CoreError::Cancelled promptly.
async fn with_cancel<T>(
    cancel: &CancelFlag,
    fut: impl std::future::Future<Output = Result<T, CoreError>>,
) -> Result<T, CoreError> {
    tokio::pin!(fut);
    loop {
        let poll = tokio::time::sleep(Duration::from_millis(CANCEL_POLL_MS));
        tokio::pin!(poll);
        tokio::select! {
            result = &mut fut => return result,
            () = &mut poll => {
                if cancel.is_cancelled() {
                    return Err(CoreError::Cancelled);
                }
            }
        }
    }
}

pub async fn connect(endpoint: &Endpoint, cancel: &CancelFlag) -> Result<HttpStream, CoreError> {
    if cancel.is_cancelled() {
        return Err(CoreError::Cancelled);
    }
    let address = format!("{}:{}", endpoint.host, endpoint.port);
    let tcp = with_cancel(cancel, async {
        let connect = TcpStream::connect(&address);
        match tokio::time::timeout(CONNECT_TIMEOUT, connect).await {
            Ok(Ok(stream)) => {
                let _ = stream.set_nodelay(true);
                Ok(stream)
            }
            Ok(Err(_)) => Err(CoreError::ServerUnreachable {
                server: endpoint.server_id.clone(),
            }),
            Err(_) => Err(CoreError::Timeout { phase: Phase::Ping }),
        }
    })
    .await?;
    if !endpoint.tls {
        return Ok(HttpStream::Plain(tcp));
    }
    let connector = TlsConnector::from(tls_config());
    let host = endpoint.host.clone();
    let stream = with_cancel(cancel, async {
        let server_name = ServerName::try_from(host.clone())
            .map_err(|_| CoreError::invalid("server", "tls_name"))?;
        let connect = connector.connect(server_name, tcp);
        match tokio::time::timeout(CONNECT_TIMEOUT, connect).await {
            Ok(Ok(stream)) => Ok(stream),
            Ok(Err(_)) => Err(CoreError::ServerUnreachable {
                server: endpoint.server_id.clone(),
            }),
            Err(_) => Err(CoreError::Timeout { phase: Phase::Ping }),
        }
    })
    .await?;
    Ok(HttpStream::Tls(Box::new(stream)))
}

#[derive(Debug, Clone, Copy)]
pub enum BodyMode {
    Length(u64),
    Chunked { remaining: u64 },
    Eof,
}

/// Open a GET request and parse the response status/headers. Returns leftover body state.
pub async fn get(
    endpoint: &Endpoint,
    path: &str,
    cancel: &CancelFlag,
) -> Result<(HttpStream, BodyMode), CoreError> {
    let mut stream = connect(endpoint, cancel).await?;
    let host_header = if endpoint.tls {
        endpoint.host.clone()
    } else {
        format!("{}:{}", endpoint.host, endpoint.port)
    };
    let request = format!(
        "GET {path} HTTP/1.1\r\nHost: {host_header}\r\nUser-Agent: NetNegahban/1.0\r\nAccept: */*\r\nConnection: close\r\n\r\n"
    );
    stream.write_all(request.as_bytes()).await?;
    stream.flush().await?;
    let mode = read_headers(&mut stream, cancel).await?;
    Ok((stream, mode))
}

/// Open a POST request with a streaming body; caller writes body via returned stream.
pub async fn post_open(
    endpoint: &Endpoint,
    path: &str,
    content_length: u64,
    cancel: &CancelFlag,
) -> Result<HttpStream, CoreError> {
    let mut stream = connect(endpoint, cancel).await?;
    let host_header = if endpoint.tls {
        endpoint.host.clone()
    } else {
        format!("{}:{}", endpoint.host, endpoint.port)
    };
    let request = format!(
        "POST {path} HTTP/1.1\r\nHost: {host_header}\r\nUser-Agent: NetNegahban/1.0\r\nAccept: */*\r\nContent-Type: application/octet-stream\r\nContent-Length: {content_length}\r\nConnection: close\r\n\r\n"
    );
    stream.write_all(request.as_bytes()).await?;
    Ok(stream)
}

pub async fn write_body(stream: &mut HttpStream, data: &[u8]) -> Result<(), CoreError> {
    stream.write_all(data).await
}

pub async fn flush_stream(stream: &mut HttpStream) -> Result<(), CoreError> {
    stream.flush().await
}

pub async fn finish_post(
    stream: &mut HttpStream,
    cancel: &CancelFlag,
    phase: Phase,
) -> Result<(), CoreError> {
    read_headers_with_phase(stream, cancel, phase).await?;
    Ok(())
}

async fn read_headers(stream: &mut HttpStream, cancel: &CancelFlag) -> Result<BodyMode, CoreError> {
    read_headers_with_phase(stream, cancel, Phase::Download).await
}

async fn read_headers_with_phase(
    stream: &mut HttpStream,
    cancel: &CancelFlag,
    phase: Phase,
) -> Result<BodyMode, CoreError> {
    let mut header = Vec::with_capacity(1024);
    let mut byte = [0u8; 1];
    loop {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        let n = with_cancel(cancel, async {
            tokio::time::timeout(Duration::from_secs(5), stream.read_some(&mut byte))
                .await
                .map_err(|_| CoreError::Timeout { phase })?
        })
        .await?;
        if n == 0 {
            return Err(CoreError::ServerUnreachable {
                server: "test endpoint".to_owned(),
            });
        }
        header.push(byte[0]);
        if header.len() > 8192 {
            return Err(CoreError::invalid("response", "header_too_large"));
        }
        if header.len() >= 4 && &header[header.len() - 4..] == b"\r\n\r\n" {
            break;
        }
    }
    let text = String::from_utf8_lossy(&header).to_ascii_lowercase();
    let status: u16 = text
        .lines()
        .next()
        .and_then(|line| line.split_whitespace().nth(1))
        .and_then(|code| code.parse().ok())
        .ok_or_else(|| CoreError::invalid("response", "bad_status_line"))?;
    if status != 200 {
        return Err(CoreError::ServerRefused {
            server: "test endpoint".to_owned(),
            status,
        });
    }
    let is_chunked = text.contains("transfer-encoding: chunked");
    let content_length = text.lines().find_map(|line| {
        line.strip_prefix("content-length:")
            .and_then(|v| v.trim().parse::<u64>().ok())
    });
    if is_chunked {
        Ok(BodyMode::Chunked { remaining: 0 })
    } else if let Some(length) = content_length {
        Ok(BodyMode::Length(length))
    } else {
        Ok(BodyMode::Eof)
    }
}

async fn read_exact_into(
    stream: &mut HttpStream,
    dest: &mut [u8],
    cancel: &CancelFlag,
) -> Result<usize, CoreError> {
    let mut filled = 0;
    while filled < dest.len() {
        if cancel.is_cancelled() {
            return Err(CoreError::Cancelled);
        }
        let n = with_cancel(cancel, async {
            tokio::time::timeout(
                Duration::from_secs(5),
                stream.read_some(&mut dest[filled..]),
            )
            .await
            .map_err(|_| CoreError::Timeout {
                phase: Phase::Download,
            })?
        })
        .await?;
        if n == 0 {
            break;
        }
        filled += n;
    }
    Ok(filled)
}

async fn read_line(stream: &mut HttpStream, cancel: &CancelFlag) -> Result<String, CoreError> {
    let mut line = Vec::with_capacity(16);
    let mut byte = [0u8; 1];
    loop {
        let n = with_cancel(cancel, async {
            tokio::time::timeout(Duration::from_secs(5), stream.read_some(&mut byte))
                .await
                .map_err(|_| CoreError::Timeout {
                    phase: Phase::Download,
                })?
        })
        .await?;
        if n == 0 || byte[0] == b'\n' {
            break;
        }
        if byte[0] != b'\r' {
            line.push(byte[0]);
        }
    }
    Ok(String::from_utf8_lossy(&line).into_owned())
}

/// Read up to `buf.len()` (and never more than `max_read`) body bytes.
/// Returns 0 when the response body finished. Handles Content-Length, chunked and EOF.
pub async fn read_body_chunk(
    stream: &mut HttpStream,
    buf: &mut [u8],
    mode: &mut BodyMode,
    max_read: usize,
    cancel: &CancelFlag,
) -> Result<usize, CoreError> {
    let limit = buf.len().min(max_read);
    if limit == 0 {
        return Ok(0);
    }
    match mode {
        BodyMode::Length(remaining) => {
            if *remaining == 0 {
                return Ok(0);
            }
            let want = limit.min(usize::try_from(*remaining).unwrap_or(usize::MAX));
            let n = with_cancel(cancel, async {
                tokio::time::timeout(Duration::from_secs(10), stream.read_some(&mut buf[..want]))
                    .await
                    .map_err(|_| CoreError::Timeout {
                        phase: Phase::Download,
                    })?
            })
            .await?;
            if n == 0 {
                *remaining = 0;
                return Ok(0);
            }
            *remaining -= n as u64;
            Ok(n)
        }
        BodyMode::Eof => {
            let n = with_cancel(cancel, async {
                tokio::time::timeout(Duration::from_secs(10), stream.read_some(&mut buf[..limit]))
                    .await
                    .map_err(|_| CoreError::Timeout {
                        phase: Phase::Download,
                    })?
            })
            .await?;
            Ok(n)
        }
        BodyMode::Chunked { remaining } => {
            if *remaining == 0 {
                let line = read_line(stream, cancel).await?;
                let size_text = line.split(';').next().unwrap_or("").trim();
                let size = u64::from_str_radix(size_text, 16)
                    .map_err(|_| CoreError::invalid("response", "bad_chunk_size"))?;
                if size == 0 {
                    return Ok(0);
                }
                *remaining = size;
            }
            let want = limit.min(usize::try_from(*remaining).unwrap_or(usize::MAX));
            let n = with_cancel(cancel, async {
                tokio::time::timeout(Duration::from_secs(10), stream.read_some(&mut buf[..want]))
                    .await
                    .map_err(|_| CoreError::Timeout {
                        phase: Phase::Download,
                    })?
            })
            .await?;
            if n == 0 {
                return Err(CoreError::ServerUnreachable {
                    server: "test endpoint".to_owned(),
                });
            }
            *remaining -= n as u64;
            if *remaining == 0 {
                // consume trailing CRLF
                let mut crlf = [0u8; 2];
                let got = read_exact_into(stream, &mut crlf, cancel).await?;
                if got != 2 {
                    return Err(CoreError::ServerUnreachable {
                        server: "test endpoint".to_owned(),
                    });
                }
            }
            Ok(n)
        }
    }
}

/// Build endpoint path, substituting `{bytes}` when present.
#[must_use]
pub fn download_path_for(endpoint: &Endpoint, requested_bytes: u64) -> String {
    if endpoint.download_path.contains("{bytes}") {
        endpoint
            .download_path
            .replace("{bytes}", &requested_bytes.to_string())
    } else {
        endpoint.download_path.clone()
    }
}
