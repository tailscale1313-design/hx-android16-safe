# HX Safe — Android 16 local app

HX Safe is a plain-local Android application for bounded, non-destructive assessment. It uses one target box and an optional plain-English intent, then reports ranked remediation paths. It does not brute-force credentials, bypass authentication, open authenticated sessions, dump secret contents, or execute payloads.

## Build pipeline

The repository includes the Gradle wrapper pinned to Gradle 8.9. The app targets API 35, supports Android 8.0/API 26 and newer, uses Java 17 bytecode, and gives debug builds the `.debug` application ID suffix so debug and release can coexist.

Debug builds do not require a signing configuration:

```bash
./gradlew assembleDebug
```

Release builds are unsigned locally unless all four signing environment variables are supplied. GitHub Actions supplies them from encrypted repository secrets and builds both a signed AAB and a signed APK:

```bash
./gradlew bundleRelease assembleRelease
```

Required GitHub Actions secrets:

- `HX_KEYSTORE_BASE64` — base64-encoded release keystore.
- `HX_KEYSTORE_PASSWORD` — keystore password.
- `HX_KEY_ALIAS` — dedicated release alias.
- `HX_KEY_PASSWORD` — alias password.

Never commit a keystore, passwords, `local.properties`, or generated APK/AAB files. The workflow uploads debug artifacts on pushes to `main`; release artifacts run on manual dispatch or a `v*` tag.

## Verification status

The project now contains the wrapper and CI configuration. Local Android compilation could not be completed in the current sandbox because it has Java 21 but no Android SDK or local Gradle installation; the wrapper will report the missing SDK when run here. GitHub Actions provides the clean Android build environment.

## Published release link

`ReleaseStatus.kt` contains `ReleaseConfig.manifestUrl`. Point it at a small JSON file served by your release host:

```json
{"version":"1.0.1","apkUrl":"https://downloads.example.test/hx-1.0.1.apk","notes":"First published build"}
```

The app's **Check release** action then displays the published version and APK link. No endpoint or published APK exists in this sandbox yet.

## Extension points

`Connector` and `Skill` interfaces in `HxEngine.kt` are the intended space for future authorized integrations. New integrations must preserve the no-credential, bounded-request boundary.
