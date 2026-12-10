# HX Safe — Android 16 local app

HX Safe is a plain-local Android 16 application for bounded, non-destructive security assessment. It uses one target box and an optional plain-English intent, then reports ranked remediation paths. It does not brute-force credentials, bypass authentication, open authenticated sessions, dump secret contents, or execute exploit payloads.

## Build

Open `/home/ubuntu/hx` in Android Studio with an Android 16 / API 36 SDK installed and run the `app` configuration. The sandbox does not currently contain Gradle or an Android SDK, so a local APK build could not be verified here.

## Published release link

`ReleaseStatus.kt` contains `ReleaseConfig.manifestUrl`. Point it at a small JSON file served by your release host:

```json
{"version":"1.0.1","apkUrl":"https://downloads.example.test/hx-1.0.1.apk","notes":"First published build"}
```

The app's **Check release** action then displays the published version and APK link. No endpoint or published APK exists in this sandbox yet, so there is not currently a real build URL to report.

## Posture

The app starts in **PASSIVE ONLY** mode. The operator must explicitly enable the authorization checkbox before bounded HTTP checks run. Checks are capped to short timeouts and a 64 KiB response body. The app only uses safe hooks: `dump_file` metadata exposure checks and inert response/error-marker probes. No credential-bearing hooks are implemented.

## Extension points

`Connector` and `Skill` interfaces in `HxEngine.kt` are the intended space for future authorized integrations:

- `Connector`: optional local adapter for an external service or data source.
- `Skill`: optional non-destructive assessment capability receiving the target and intent.

Register implementations through `HxExtensions.connectors` and `HxExtensions.skills`. New integrations must preserve the no-credential, bounded-request boundary.

## Project layout

- `app/src/main/java/com/hx/safe/MainActivity.kt` — Compose UI.
- `app/src/main/java/com/hx/safe/HxEngine.kt` — safe analyzer, findings, connector and skill slots.
- `app/src/main/AndroidManifest.xml` — Android 16 app declaration and Internet permission.
- `hx.py` and `hxcore/` — the earlier safe Python CLI prototype retained alongside the mobile app.
