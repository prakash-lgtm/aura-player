# Part 2 — Current-State Assessment

> Historical baseline: this assessment describes the source before the
> 2026-07-27 repair. It is intentionally retained as audit evidence. For the
> checked-in implementation and verification status, use
> [Part 16](16-implementation-completion-report.md).

## 1. Summary

**Classification:** UI-rich Android prototype  
**Production status:** Not releasable  
**Security status:** Must not advertise or ship the current private vault  
**Build status:** Not reproducible from the checked-in repository  
**Test status:** No unit or instrumented tests

The repository contains approximately 3,677 lines across 26 Kotlin files. It has a native Android application and a separate static HTML mockup.

## 2. Repository map

| Path | Current purpose |
|---|---|
| `app/` | Native Android application. |
| `app/src/main/java/com/auraplayer/app/` | Kotlin source using Compose, Media3, Room, and Hilt. |
| `app/src/main/AndroidManifest.xml` | Permissions, activity, and playback service declarations. |
| `gradle/` and Gradle files | Build configuration; wrapper JAR is missing. |
| `web_preview/index.html` | Standalone visual simulation described in Part 3. |

There is no backend server, web API, cloud database, authentication service, APK, AAB, release key, privacy policy, CI configuration, or test source set.

## 3. Current technology stack

- Kotlin 1.9.22
- Android Gradle Plugin 8.2.2
- Jetpack Compose with the February 2024 BOM
- Media3/ExoPlayer 1.2.1
- Room 2.6.1
- Hilt 2.50
- Coil 2.5.0
- WorkManager and OkHttp dependencies, although no real download workflow exists
- `security-crypto:1.1.0-alpha06`, used by a disconnected `SecurityManager`
- Minimum API 29, compile/target API 35

The dependencies are a 2023/2024-era set and need a planned upgrade, not an untested bulk version change.

## 4. Feature inventory

| Feature | Status | Current behavior |
|---|---|---|
| MediaStore scan | PARTIAL | Queries audio/video and inserts results into Room. Permission timing, API 29 columns, storage volumes, stale rows, and main-thread work are defective. |
| Local audio playback | PARTIAL | ExoPlayer plays selected items. Library selection usually creates a one-item queue. Errors and lifecycle are incomplete. |
| Local video playback | PARTIAL | A screen-local ExoPlayer provides play/pause, seek, speed, embedded track selection, resize, and a PiP button. |
| HLS/DASH | ENGINE DEPENDENCY ONLY | Dependencies exist, but there is no URL input, validation, or user flow. |
| Background audio | BROKEN ARCHITECTURE | A `MediaSessionService` exists, but the UI controls a singleton player directly and does not use a `MediaController`. |
| Notification/lock-screen control | UNVERIFIED/BROKEN | Service permission is misconfigured and the created notification channel is not integrated into a complete flow. |
| Playlists | PARTIAL | Room entities and UI exist. There are no migration, concurrency, reorder, import/export, or robust deletion tests. |
| Favorites | PARTIAL | A database flag can be toggled. |
| Recently played/most played | NOT CONNECTED | Database queries exist, but playback does not persist progress/history. |
| Continue watching | NOT CONNECTED | Query exists, but video progress is never saved. |
| External subtitles | FALSE CLAIM | UI says matching `.srt` or `.ass` files load automatically; no sidecar discovery or subtitle configuration is implemented. |
| Embedded subtitles | PARTIAL | Media3 text track groups can be shown and selected. |
| Multiple audio tracks | PARTIAL | First track in an audio group can be overridden; selection state and edge cases need work. |
| PiP | PARTIAL | Manual entry exists; lifecycle, actions, process death, and device behavior are not complete. |
| Equalizer | EXPERIMENTAL | Android audio effects are created with assumed five bands/ranges; device capability and errors are swallowed. |
| Visualizer | SIMULATION | It is an animation and does not visualize real audio samples. |
| Sleep timer | PLACEHOLDER | Selecting a duration only closes the dialog. |
| Lyrics | PLACEHOLDER | Button has an empty handler. |
| Downloads | DATA MODEL ONLY | Entity, DAO, OkHttp, WorkManager, and settings labels exist; no download implementation exists. |
| Settings | PLACEHOLDER | Switches use screen-local `remember` state and do not persist or change behavior. |
| Vault | UNSAFE/FALSE | Default PIN `1234`, biometric bypass, no encryption, no file movement, and no persistence. |
| Open-with intents | BROKEN | Manifest advertises audio/video `ACTION_VIEW`, but `MainActivity` does not process the incoming URI. |
| Broad format support | UNPROVEN | MIME lists are unused and no software decoder extensions are packaged. |

## 5. Critical source findings

### 5.1 Incomplete build handoff

`gradle/wrapper/gradle-wrapper.jar` is missing. Running:

```text
gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

fails before Gradle starts. There is also no Unix `gradlew`, no `app/proguard-rules.pro`, and no release signing configuration.

### 5.2 Android version mismatch

`app/build.gradle.kts` declares `minSdk = 29`, excluding Android 9 and older. The scanner unconditionally projects `MediaStore.Audio.Media.GENRE` and `BITRATE`, which were added at API 30. Android 10 is therefore declared supported but can fail during scanning.

### 5.3 Permission race

`MainActivity` launches a permission request and ignores its result. `HomeScreen` starts a scan immediately. On first launch, the scan can run before permission is granted. Granting permission does not automatically retry it.

### 5.4 Main-thread scanning and stale data

`LibraryViewModel.refresh()` calls synchronous ContentResolver scanning from its default main coroutine. A large library can cause visible jank or an ANR. Refresh only upserts scanned rows and does not remove records for deleted or inaccessible files.

### 5.5 Player ownership

There are three player approaches:

1. `AudioPlayerController`, a process-wide singleton player.
2. `PlaybackService`, wrapping that player in a `MediaSession`.
3. `VideoPlayerController`, unused, while `VideoPlayerScreen` creates a fourth screen-local player instance.

Ownership and release behavior are inconsistent. The target must have one authoritative playback layer.

### 5.6 Misleading error recovery

`VideoPlayerScreen.onPlayerError()` calls `prepare()` and `play()` again for every error. Unsupported or corrupt media can enter a retry loop while displaying “Optimizing playback.”

### 5.7 Unsafe vault

`VaultScreen`:

- Stores `1234` in Compose state.
- Displays the default PIN.
- Unlocks biometrics without `BiometricPrompt`.
- Stores selected IDs only in memory.
- Does not invoke `SecurityManager`, `VaultDao`, or encryption.
- Does not modify MediaStore visibility or protect the original file.

The `web_preview` separately claims AES-256 after checking the same PIN, also without encryption.

### 5.8 Manifest defects

The manifest includes unused or inappropriate declarations:

- `SYSTEM_ALERT_WINDOW` is not required for PiP.
- `RECEIVE_BOOT_COMPLETED` has no receiver or implemented resumption.
- Network and Wi-Fi permissions have no current product use.
- Legacy write storage is unused.
- Legacy fingerprint permission is redundant for the target.
- Playback service incorrectly requires `BIND_NOTIFICATION_LISTENER_SERVICE`.
- `allowBackup="true"` has no data extraction or backup rules.
- `largeHeap="true"` masks rather than fixes memory pressure.

## 6. What is not present

- No evidence-based “99% format” implementation.
- No VLC/libVLC, FFmpeg video engine, bundled Media3 software decoder extension, or custom codec pack.
- No decoder capability screen or diagnostic export.
- No network media URL input.
- No proprietary extension parser.
- No DRM integration.
- No true secure vault.
- No Play Console configuration or verified signing identity.
- No accessibility audit.
- No crash reporting or structured playback telemetry.
- No format test corpus or device lab results.

## 7. Malware/source review boundary

The reviewed source contains no obvious data exfiltration, malicious URL, package installation, dynamic code loading, SMS/contact access, or accessibility-service abuse. This does not prove that a separately supplied APK matches this source. A production handoff requires reproducible building and signer/hash verification.

## 8. Baseline conclusion

The current UI can be reused selectively. The playback lifecycle, scanner, permission flow, service ownership, security claims, release process, and tests require production engineering. Development should follow Part 11 rather than adding more visible feature switches.
