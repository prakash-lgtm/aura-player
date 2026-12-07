# AuraPlayer

AuraPlayer is an offline-first Android audio and video player built with Kotlin, Jetpack Compose, AndroidX Media3, Room, and Hilt, currently in release-candidate hardening. Its Media3 playback service, local library indexing, playlists, user preferences, and Android Keystore-backed encrypted media vault are implemented and covered by unit/migration tests and CI verification.

Public store distribution still requires physical-device/media-corpus testing, owner-controlled release signing, independent cryptographic review, and Google Play pre-launch checks.

> **Honest format scope:** AuraPlayer does **not** claim VLC-like universal playback or "99% of formats." Actual playback support depends on container/extractor support in the packaged Media3 engine and the hardware/software decoders available on each Android device.

---

## Key Capabilities & Architecture

- **Unified Media3 Playback Service:** [`PlaybackService`](app/src/main/java/com/auraplayer/app/service/PlaybackService.kt) owns the single `ExoPlayer` and `MediaSession` instance; Compose UI screens connect via `MediaController` rather than spawning competing players.
- **Authenticated Encrypted Vault:** [`VaultKeyManager`](app/src/main/java/com/auraplayer/app/data/vault/VaultKeyManager.kt), [`VaultFileCodec`](app/src/main/java/com/auraplayer/app/data/vault/VaultFileCodec.kt), and [`VaultDataSourceFactory`](app/src/main/java/com/auraplayer/app/data/vault/VaultDataSourceFactory.kt) wrap per-file random 256-bit keys with a non-exportable Android Keystore AES-256-GCM key, encrypt media into independent 1 MiB authenticated chunks with a SHA-256 manifest, and stream directly into Media3 without creating plaintext temp files.
- **Local Library & Room Persistence:** Scans `MediaStore` and Storage Access Framework (SAF) document trees on IO dispatchers, storing tracks, playlists, playback queue, and history across explicit Room schema migrations (versions 4–8) with DataStore preferences.
- **Privacy-First Permissions:** Zero `INTERNET` permission, `ACCESS_NETWORK_STATE` stripped from transitive dependencies, `allowBackup="false"`, and OS-version-aware media permissions (`API 23–36`).
- **Diagnostics & Error Mapping:** Reports the selected Media3 decoder and classifies hardware/software decoding on Android 10+ alongside bounded retry error handling.

---

## Tech Stack

- **Language & UI:** Kotlin 2.3, Jetpack Compose, Material 3, Navigation Compose, Coil
- **Playback:** AndroidX Media3 (ExoPlayer, MediaSession, UI, Extractor, DataSource)
- **Persistence & DI:** Room (KSP, exported schemas), Preferences DataStore, Dagger Hilt
- **Security:** Android Keystore (AES-256-GCM), AndroidX Biometric / Device Credential auth
- **Quality & CI:** JUnit 4, Kotlin Coroutines Test, Room Testing, Android Lint, GitHub Actions

---

## Documentation

Development follows the indexed engineering documentation in [docs/README.md](docs/README.md):

1. [Product definition](docs/01-product-definition.md)
2. [Implementation completion report](docs/16-implementation-completion-report.md)
3. [Playback and decoder strategy](docs/06-playback-formats-decoders.md)
4. [Release handoff checklist](docs/17-release-handoff-checklist.md)
5. [Privacy policy draft](docs/18-privacy-policy-draft.md)

> Note: The `web_preview` directory is a static non-functional visual mockup, not the Android application or a production website. See [docs/03-web-preview.md](docs/03-web-preview.md).

---

## Build & Verification

### Prerequisites

- **JDK 17 or 21** (Android Studio's bundled JBR is supported).
- **Android SDK Platform 36** and **Build Tools 35+**.

Check `java -version` before building. The current Gradle/Kotlin toolchain does not start under Java 25; set `JAVA_HOME` to JDK 17 or Android Studio's JBR 21 if Java 25 is your system default.

### Run Build, Lint & Tests

Windows (PowerShell):

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

macOS / Linux:

```bash
./gradlew assembleDebug lintDebug testDebugUnitTest
```

To also compile Android instrumentation tests and verify the release bundle:

```bash
./gradlew testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug bundleRelease
```

### Release Signing

Release artifacts require an owner-controlled keystore supplied outside Git via environment variables (never distribute the debug APK as a production release):

- `AURA_RELEASE_STORE_FILE`
- `AURA_RELEASE_STORE_PASSWORD`
- `AURA_RELEASE_KEY_ALIAS`
- `AURA_RELEASE_KEY_PASSWORD`

Then run `bundleRelease`. Without all four variables, Gradle generates an unsigned release bundle suitable only for build verification.

---

## Contributing & License

- Contributions are welcome—please read [CONTRIBUTING.md](CONTRIBUTING.md) first.
- Licensed under the [MIT License](LICENSE).
