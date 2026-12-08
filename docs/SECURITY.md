# AUTRIX security and privacy review

Reviewed against the source in this repository. "Checked by test" means an automated test in the repo covers it; everything else is a code review finding. Nothing here has been checked on a real head unit yet.

## Vehicle safety

| Rule | How it is enforced |
|---|---|
| OBD-II is read-only | `ObdCommandPolicy` allows only adapter setup (AT) commands from a fixed list, mode 01 (current data) and mode 03 (stored trouble codes). `Elm327Client.send` refuses anything else before a byte reaches the adapter. **Checked by test** (`ObdTest`, `Elm327ClientTest`): mode 04 (clear codes), 08 (control) and 2F (I/O control) are blocked. |
| No vehicle control | No code path writes to the car. Diagnostics can read codes but never clear them. |
| Demo data is labelled | Demo values are `Reading.Demo`, shown with a "DEMO DATA" badge, and never trigger car warnings. **Checked by test** (`ObdTest`, `IntelligenceTest`). |
| No made-up readings | Missing values are `Reading.Unavailable` and shown as "—". Weather is never guessed; a stale report is labelled "LAST UPDATE". |
| Driving restrictions | Typing (destinations, assistant, garage), adapter changes and home-panel edits are disabled while driving. **Checked by test** (`CockpitInteractionTest`). No video is played. |

## Permissions (all asked for only when the feature is opened)

| Permission | Used for |
|---|---|
| Location (coarse/fine) | Your position on the OSM map and local weather. Weather sends coordinates rounded to about 1 km. |
| Notification access | Reading the active media session for track info and play/pause/skip. Notifications are not read or stored. |
| BLUETOOTH_CONNECT (Android 12+) | Connecting to an already paired OBD-II adapter. No scanning. |
| INTERNET, NETWORK_STATE | Map tiles, place search, weather, assistant backend, update check; Wi-Fi status. |
| REQUEST_INSTALL_PACKAGES | Handing a downloaded AUTRIX update to Android's installer. Android asks the driver to allow it once, and to confirm every install. |

## Network

- All endpoints are HTTPS: OpenStreetMap tiles, Nominatim search (only when the user presses Go), Open-Meteo, and the assistant backend (the app refuses a non-HTTPS backend URL).
- No analytics or tracking libraries.
- Updates: AUTRIX asks `api.github.com` for this repository's latest release (no account, no data about the driver; at most every 6 hours, or when "Check for updates" is tapped). The update downloads only from `https://github.com/` addresses, over HTTPS redirects only, and must match GitHub's SHA-256 digest of the release file before it is installed. Android's installer then asks the driver to confirm, and Android rejects any file not signed with the same key as the installed app. Installing is only offered when Parked. **Checked by test** (`UpdatesTest`, `UpdateFlowTest`).
- No AI API key is in the app. `backend/` holds it server-side and limits each address to 20 requests a minute, with an optional device token. Only whitelisted context fields are forwarded, never location. **Checked by test** (`backend/server.test.mjs`).

## Data on the unit

- Saved destinations, vehicles and settings stay in the app's private storage (Room, DataStore). Cloud backup and device transfer are off (`allowBackup=false` plus data-extraction rules).
- The last weather report is cached in app storage to show offline.

## Exported components

- `MainActivity`: exported, because it is the launcher and HOME activity.
- `UpdateInstallReceiver`: not exported; only Android's installer reaches it, through AUTRIX's own pending intent.
- `AutrixNotificationListener`: exported, as Android requires, but protected by `BIND_NOTIFICATION_LISTENER_SERVICE`, so only the system can bind to it.

## Release

- Release builds are minified with R8. Signing keys are read from environment variables (`AUTRIX_KEYSTORE`, `AUTRIX_KEYSTORE_PASSWORD`, `AUTRIX_KEY_ALIAS`, `AUTRIX_KEY_PASSWORD`) and are never committed.

## Open items

- Test on real hardware: an ELM327 adapter, the head unit's speech recognizer and its GPS.
- The device token is extractable from an APK. Treat it as a speed bump and keep the backend's rate limits on.

## Test-build signing key
`app/autrix-test.keystore` is committed on purpose and is **public**. It signs debug test builds only (the
"AUTRIX test build" download on GitHub Releases), so each test build installs over the previous one.
Anyone could sign an APK with it, so install test builds only from this repository's Releases page.
Production releases must be signed with a private key (`scripts/make-keystore.sh`), which never enters the repository.
