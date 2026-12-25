# Data safety answers — NetNegahban 1.0.0

Source of truth: `docs/05-privacy-security.md` data inventory (verified by `PrivacyTest` and
`scripts/ci/check-privacy.sh`).

## Does the app collect or share user data?
- **No data collected**, **no data shared** with the developer or third parties.
- No account, no advertising ID, no analytics, no crash-reporting SDK, no cloud sync.
- No location history, contacts, SMS, files, browsing history, camera, microphone or clipboard access.
- Crash reports are local-only files on the device; nothing is uploaded unless the user explicitly
  chooses to share the report through the system share sheet.
- Wi-Fi scan results, SSID/BSSID and user-entered ping targets stay in memory or on-device as
  explicitly described in `docs/05`; SSID/BSSID are never persisted.
- Export/import files, share cards and reports are created only by explicit user action and go to
  the destination the user chooses.

## Data used for app functionality (on-device only)
- Speed/ping/DNS test results, daily usage snapshots, plan details, outage samples, diagnosis
  history, settings, guardian local counters and widget cache. All are stored in app-private
  storage with `allowBackup=false`, excluded from cloud backup and device transfer, and erased by
  the in-app one-tap wipe.

## Network use disclosure
- Internet is used only when the user starts a speed test (`speed.cloudflare.com`), ping target the
  user selects, or DNS benchmark resolvers the user selects. No background network probes exist;
  the guardian network probe budget is always 0 (`GuardianTest`).
- Test traffic contains no identifiers; like any internet test the destination server sees the
  source IP address and byte count, which is disclosed in the privacy screen and help centre.

## Permissions declaration mapping
| Permission | Purpose | Optional / degrades |
|---|---|---|
| INTERNET, ACCESS_NETWORK_STATE | User-started tests and connection status | Tests unavailable; local screens work |
| ACCESS_WIFI_STATE | Wi-Fi channel analysis | Current connection only |
| ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION | Nearby Wi-Fi scan list on Android 12 and lower | No neighbour list; never stored/sent |
| POST_NOTIFICATIONS | Optional plan alerts and guardian | In-app banners only |
| PACKAGE_USAGE_STATS | Per-app usage totals | Manual plan usage entry |
| FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC | Optional local-only guardian | WorkManager fallback |
| RECEIVE_BOOT_COMPLETED | Restart enabled guardian after reboot/update | Manual restart on next open |
| WAKE_LOCK (merged from WorkManager) | Short system wake lock for scheduled local check | Jobs delayed; app holds no wake locks |

## Security practices
- Data is encrypted in transit for test endpoints (TLS verified; cleartext disabled in network
  security config); TLS validation is never disabled (CI gate `check-security.sh`).
- No data is backed up or transferred off device; user can request deletion via in-app wipe.
- Privacy policy hosting URL is an owner item (`docs/08-release.md` §4); the in-app privacy screen
  is the primary disclosure until hosted.
