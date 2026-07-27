# Part 16 - Implementation Completion Report

- Report date: 2026-07-27
- Application: AuraPlayer for Android
- Package: `com.auraplayer.app`
- Version: `1.0.0` (`versionCode 3`)

## 1. Executive result

The source has been converted from a UI-heavy prototype into a coherent,
buildable Android media player. The implementation work in this repository is
complete for the defined Release 1 scope. It is not yet approved for public
production distribution because signing, independent security review,
physical-device/media-corpus testing, store declarations, and Play pre-launch
checks require the application owner and external systems.

The app is a local-first audio and video player. It scans Android MediaStore
and user-selected document folders, opens individual documents, organizes a
Room-backed library, and plays through a single Media3 session. It has no
backend, account system, analytics SDK, advertising SDK, remote streaming URL
workflow, or Internet permission.

AuraPlayer does not promise "all formats," "99% of formats," or equivalence
with VLC, MX Player, or any other player. Actual support is the intersection of
Media3 container/extractor support, the tracks inside the file, Android device
decoders, and tested subtitle behavior.

## 2. What is implemented

### 2.1 Build and release foundation

- Gradle wrapper 8.13 is checked in for Windows and Unix.
- Android Gradle Plugin 8.13.2, Kotlin 2.3.20, KSP 2.3.9, and JDK 17 bytecode
  configuration are aligned.
- `compileSdk` and `targetSdk` are 36; `minSdk` is 23.
- Dependency versions are centralized in `gradle/libs.versions.toml`.
- Debug has a separate `.debug` application ID and version suffix.
- Release enables R8 minification and resource shrinking.
- Release signing is loaded only from four `AURA_RELEASE_*` environment
  variables. No key or password is stored in the repository.
- The CI workflow runs unit tests, Android-test compilation, lint, debug build,
  and release bundle build.
- Room schema exports, migration tests, ProGuard configuration, adaptive
  launcher icons, backup rules, and a monochrome launcher icon are present.

### 2.2 Android access and compatibility

- Media permissions are selected by OS version; the app no longer immediately
  asks on first display.
- A user can use **Open file** without granting broad media-library access.
- Android Storage Access Framework folder grants are persisted and managed as
  library sources.
- MediaStore scanning runs on an IO dispatcher, scans available external
  volumes, API-gates columns, and does not depend on the private `_data` path.
- Removed or unavailable content is reconciled without destroying favorites,
  playlist membership, play count, or prior progress.
- Open-with `ACTION_VIEW` intents are handled for audio/video content URIs.
- Notification permission is requested at the point background playback needs
  it.
- Picture-in-picture and edge-to-edge behavior are declared for compatible
  devices.
- There is no `INTERNET` or `ACCESS_NETWORK_STATE` permission in the release
  manifest.

### 2.3 Library and persistence

- MediaStore, individual document, and recursive document-tree inputs are
  supported.
- Custom or renamed extensions can be admitted using content metadata probing;
  an extension alone is never treated as decode proof.
- Songs, videos, albums, artists, genres, and folders use real Room queries.
- Album, artist, genre, and folder rows open real filtered lists.
- Favorites, play count, progress, recently played data, and queue state
  persist.
- Playlists have foreign keys and cascade behavior. Appending assigns ordering
  atomically and duplicate entries are ignored.
- Settings persist in DataStore, including system/light/dark theme and dynamic
  color.
- Explicit Room migrations exist through schema version 8. No destructive
  migration fallback is configured.

### 2.4 Playback

- `PlaybackService` is the only ExoPlayer owner.
- Compose screens connect through a MediaController rather than creating
  competing players.
- Audio and video use the same queue, playback position, repeat/shuffle state,
  speed, session, and persistence path.
- MediaSession integration supplies notification, lock-screen, headset, and
  Bluetooth transport controls.
- Audio focus, becoming-noisy handling, and playback wake mode are enabled.
- Queue playback, seeking, repeat, shuffle, speed, sleep timer, embedded track
  selection, external subtitle selection, resize modes, and picture-in-picture
  are implemented.
- Process-state restoration discards inaccessible queue records. If the saved
  current record is missing, the surviving queue begins at 0:00.
- Playback progress is periodically stored and flushed on pause/end/shutdown.
- Errors are mapped to actionable categories; retry is bounded to transient
  failures and permanent failures do not loop.
- Renderer decoder fallback is enabled.
- The details panel reports the decoder name actually selected by Media3.
  Android 10 and later also classify it as hardware or software when the
  platform reports that fact; older devices show unknown rather than guessing.

### 2.5 Private vault

The prototype PIN screen and false encryption claim were removed. The current
vault provides:

- Android Keystore AES-256-GCM wrapping key that is non-exportable and requires
  strong biometric or device credential authentication.
- A five-minute authentication validity window, `FLAG_SECURE`, and automatic
  UI lock when the app stops.
- A random 256-bit content key per imported file.
- Envelope format version 2 with independent authenticated 1 MiB chunks for
  random-access playback.
- A separately authenticated manifest containing plaintext length and SHA-256.
- Encrypted title metadata using the vault item ID as associated data.
- Import through an encrypted temporary file, full decrypt/hash verification,
  filesystem sync, atomic publish, and database rollback on failure.
- Playback directly from the encrypted file through a custom Media3 DataSource;
  no plaintext playback copy is written.
- Export through Android's create-document flow, explicit deletion
  confirmation, stale import cleanup, and vault exclusion from backup.
- The original source file is deliberately left unchanged after import. The UI
  must not describe this as "move" or "hide original."

Security boundary: there is no recovery if the Android device key/security
state invalidates the Keystore key. This design still requires independent
cryptographic review, device tests, backup/restore tests, and adversarial tests
before public claims such as "secure vault" are approved.

## 3. Deliberately unsupported or removed

- No fake four-digit PIN, default PIN, or biometric bypass.
- No simulated equalizer or fake visualizer.
- No fake download manager, online video service, URL streaming screen,
  cloud/account sync, analytics, ads, or tracking.
- No bundled VLC, FFmpeg, or native software-video decoder.
- No DRM-content workflow.
- No unsupported Dolby, DTS, 4K/8K, Hi-Res, universal subtitle, HW+, or
  percentage-based compatibility claim.
- "Lossless" labeling is limited to identified FLAC/ALAC records and is not a
  statement about output-path bit-perfect behavior.
- The `web_preview` folder remains a static visual mockup, not the Android
  application and not a hosted product website.

## 4. Database changes

Room is now schema version 8.

| Migration | Purpose |
|---|---|
| 3 to 4 | Adds durable source and availability fields to media records. |
| 4 to 5 | Discards the prototype vault representation and creates the secure vault schema. |
| 5 to 6 | Adds playlist referential integrity, cascade deletion, ordering index, and orphan cleanup. |
| 6 to 7 | Adds persisted playback queue and playback-state records. |
| 7 to 8 | Removes the unused prototype downloads table. |

Migration 4-to-5 is intentionally not compatible with any experimental
encrypted file format that was never publicly released. Existing prototype
"vault" rows contained no protected media and are removed.

## 5. Verification record

The exact final gate is run from the project root:

```powershell
.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin lintRelease bundleRelease assembleDebug
```

Covered automated checks:

- 12 JVM tests: 12 passed, 0 failed, 0 errored, 0 skipped.
- JVM permission-policy tests.
- Vault codec round-trip, random access, empty file, randomized content,
  ciphertext tamper, manifest tamper, and open-session envelope-key behavior.
- Playback error classification.
- Android Room migration tests from exported schemas 5 and 6 to the latest
  schema; these compile in CI but require a device/emulator to execute.
- Release lint, R8/minification, resource shrink, AAB packaging, and debug APK
  packaging.

Latest lint result: 0 errors and 36 warnings. The remaining warnings are
non-blocking update/adaptive-icon compatibility notices; they are not hidden by
a lint baseline.

No Android device or configured emulator was available in this workspace, so
`connectedDebugAndroidTest`, real media decoding, notification, Bluetooth,
picture-in-picture, storage-provider, biometric/credential, thermal, and
accessibility behavior have not been certified here.

Release outputs are generated under:

| Artifact | Bytes | SHA-256 |
|---|---:|---|
| `app/build/outputs/bundle/release/app-release.aab` | 8,854,799 | `4A2E3DCDB828C22FDF34D7565868BBA27BD8F968F5DA1739970C9F0C8F4E1FC7` |
| `app/build/outputs/apk/debug/app-debug.apk` | 26,771,292 | `633C19D8C0C39234D0BB86CDED8203EA8B3B8303CB382246962ED63E17FEA062` |
| `app/build/outputs/mapping/release/mapping.txt` | 65,346,176 | `6753DCBF722864F034254FE234EE40231B5484C8D478E159C813F06D2D1CE9EF` |

For physical-device testing, the same debug APK is copied to
`dist/AuraPlayer-v1.0.0-device-test.apk`. It has package
`com.auraplayer.app.debug`, version `1.0.0-debug`, version code 3, and a
standard Android debug certificate. It is not a public release artifact.

The local release AAB is intentionally unsigned unless all owner-controlled
signing variables are present. `jarsigner -verify` confirmed this local AAB is
unsigned. The merged release manifest has API 23 minimum/API 36 target, is not
debuggable, and contains neither `INTERNET` nor `ACCESS_NETWORK_STATE`. The AAB
must not be uploaded or distributed as the public build until Part 17 is
complete.

## 6. Production decision

| Area | Repository status | Public-release status |
|---|---|---|
| Architecture and core code | Complete for Release 1 | Await device validation |
| Reproducible build | Passing | Await signed CI provenance |
| Unit tests | Passing | Add coverage as corpus defects are found |
| Migration test source | Compiles | Must execute on emulator/device |
| Lint/R8/package | Passing | Review remaining warnings per release |
| Format compatibility | Honest device-dependent model | Must publish corpus results |
| Vault implementation | Implemented and tamper-tested at codec level | Independent review required |
| Signing | Environment-driven support implemented | Owner key/Play App Signing required |
| Play distribution | Not performable locally | Console declarations and pre-launch required |
| Privacy/legal | Draft supplied | Publisher/legal approval required |

Conclusion: this is a release-candidate codebase, not a completed public
production release. Only the application owner can close the external gates in
Part 17.

## 7. Important source locations

| Area | Location |
|---|---|
| Build configuration | `app/build.gradle.kts`, `gradle/libs.versions.toml` |
| Manifest | `app/src/main/AndroidManifest.xml` |
| Playback authority | `service/PlaybackService.kt` |
| UI playback bridge | `service/AudioPlayerController.kt` |
| Scanner | `data/scanner/MediaScannerManager.kt` |
| Database/migrations | `data/local/AuraDatabase.kt` |
| Vault codec/key/repository | `data/vault/` |
| Settings | `data/settings/`, `ui/viewmodel/SettingsViewModel.kt` |
| Unit tests | `app/src/test/` |
| Migration tests | `app/src/androidTest/` |
| CI | `.github/workflows/android.yml` |
