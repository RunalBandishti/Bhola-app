# Ola Companion — recovered client

A Kotlin + Jetpack Compose Android app that speaks the same API as Ola Electric's
official **Companion 5.4.1** (`com.olaelectric.companion`).

Built by static analysis of the shipped APK. No official SDK, no affiliation with
Ola Electric. Personal use only.

## What was recovered

| Item | Value | Source |
|---|---|---|
| Data gateway | `https://kong2.olaelectric.com/` | `ak/r.java` |
| Auth host | `https://apps2.olacabs.com/` | `OlaLoginManager.java:114` |
| Maps host | `https://maps.olaelectric.com/` | live probe (Kong 404s these routes) |
| Endpoints | 138 paths | `tq/e.java` (KongService), `kj/a.java` (LoginApi) |
| Auth headers | `X-ACCESS-TOKEN`, `X-UDA-UUID`, `X-Device-ID`, `X-APP-VERSION` | `sq/e.java` KongInterceptor |
| Device constants | `COMPANION_APP`, `ANDROID`, versionCode `1344` | `uq/h.java` |
| Token refresh | `POST thor/v1/consumer/2w/token/refresh` + `X-REFRESH-TOKEN` | `tq/h.java` |
| Brand colour | `#D4DB28` neon lime on black | `resources.arsc` → `ola_green_flurescent_text` |
| Scooter state | 30 fields incl. `battery_soc`, `range`, `lock_status` | `ScooterStatusResponseData` |

Full contract: [`docs/API.md`](docs/API.md).

## The direct path (second app analysed)

[`docs/SOLA.md`](docs/SOLA.md) covers **Sola 1.0.5** (`dev.sola`), which talks to the
scooter over WiFi instead of the cloud. It answers what the cloud client could not:

- gRPC service `wifican.WifiCanRpc` on port **50005**, discovered by TCP probe.
- Methods: `CanDumpStream`, `WriteCanFrame`, `Get/SetVehicleOperationMode`,
  `GetVehicleIdentifiers`, `GetSwVersion`, `ExecuteADBCommand`.
- **Full UDS seed/key algorithm** for BMS/VCU/MCU with CAN IDs — implemented in
  [`tools/seedkey.py`](tools/seedkey.py).
- Modes `normal` / `service` / `mfg` via `persist.ola.security.scootermode`.
- 236-message, 1,264-signal CAN database in [`docs/sola-assets/`](docs/sola-assets/).

That path requires the scooter to expose the `olatool` WiFi-CAN bridge, and
`ExecuteADBCommand` plus its provisioning script amount to root on the vehicle.

## Screens

- **Home** — battery ring gauge, lock/unlock, range, ODO, charging estimates, lifetime savings.
- **Rides** — energy insights (Wh/km + per-mode distance bars), recent aggregate, ride list from `v1/ride-stats/history/search`.
- **Chargers** — nearby HyperChargers from `places/v1/maps/api/place/get_by_layers/json/`, with availability and wait time.
- **Settings** — endpoint, demo-data toggle, stored session.
- **Login** — phone + OTP using the recovered `v3/user/call_user` → `v4/user/verify_login_signup_otp` flow.

18 of the 138 recovered endpoints are wired across three hosts; the rest are listed in
[`docs/API.md`](docs/API.md).

## Data modes

1. **Demo** (default) — representative S1 Pro data from `MockData.kt`, so every screen works with no account.
2. **Live** — after sign-in, calls go to the real Kong gateway with the recovered headers.

Ola only issues OTPs to builds signed with its own certificate, so a self-signed clone
will normally get an API-level rejection at the OTP step. Demo mode exists so the UI
is usable regardless; if you have a valid token, add it via `TokenStore.accessToken`.

## Build

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/zulu-17.jdk/Contents/Home
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17, Android SDK 36. The Gradle wrapper needs network access on first run
(it downloads Gradle 8.9); the distribution is already cached at
`~/.gradle/wrapper/dists/gradle-8.9-bin/`.

## Risk

The API is undocumented and unversioned from the client's point of view. Ola can
change paths, rotate the client id, or ban tokens at any time. Everything here is
observed from a static snapshot of 5.4.1 — no runtime request was made during analysis.
