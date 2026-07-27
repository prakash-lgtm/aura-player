# Part 4 — Product and Engineering Requirements

## 1. Requirement language

- **MUST** is mandatory for the named release.
- **SHOULD** is expected unless an architectural decision records why not.
- **MAY** is optional.
- Release 1 means the first public production release, not the current `1.0.0` prototype label.

## 2. Functional requirements

### Library and storage

- **FR-LIB-001:** The app MUST request only the media access needed for the user’s selected workflow.
- **FR-LIB-002:** The app MUST begin a full scan only after access is granted.
- **FR-LIB-003:** Scanning MUST run off the main thread and remain cancelable.
- **FR-LIB-004:** The library MUST reconcile additions, changes, deletions, revoked access, and detached volumes.
- **FR-LIB-005:** The app MUST support MediaStore and user-selected Storage Access Framework documents/folders.
- **FR-LIB-006:** The app MUST handle all mounted MediaStore volumes supported by the chosen minimum API.
- **FR-LIB-007:** Failed or inaccessible items MUST not crash the entire scan.
- **FR-LIB-008:** Users MUST be able to rescan and understand the scan result.

### Input handling

- **FR-IN-001:** `ACTION_VIEW` audio/video URIs MUST either play or show an actionable error.
- **FR-IN-002:** The app MUST validate URI schemes and retain access only when Android grants persistable permission.
- **FR-IN-003:** Direct network input, when enabled, MUST accept only supported schemes and MUST NOT execute or download code.
- **FR-IN-004:** Unknown filename extensions SHOULD be content-sniffed safely where the selected playback engine supports it.
- **FR-IN-005:** DRM/proprietary content MUST be reported accurately; the app MUST NOT imply bypass capability.

### Playback core

- **FR-PLAY-001:** One playback layer MUST own player instances and lifecycle.
- **FR-PLAY-002:** Audio playback MUST continue through a correctly declared `MediaSessionService`.
- **FR-PLAY-003:** The UI MUST control service playback through a `MediaController` or an equally documented architecture.
- **FR-PLAY-004:** The player MUST implement play, pause, seek, next, previous, shuffle, repeat-one, repeat-all, and queue selection.
- **FR-PLAY-005:** Playback position, completion, history, and resume MUST be persisted with bounded write frequency.
- **FR-PLAY-006:** Audio focus, becoming-noisy events, headphones, Bluetooth controls, and interruptions MUST behave predictably.
- **FR-PLAY-007:** Playback MUST not retry a permanent error indefinitely.
- **FR-PLAY-008:** Errors MUST distinguish inaccessible input, network, parser/container, decoder initialization, unsupported codec/profile, DRM, and corrupt media when possible.
- **FR-PLAY-009:** The app MUST release or retain players according to documented service and screen lifecycle rules.
- **FR-PLAY-010:** Media notification metadata MUST include title, artist, artwork where available, duration, and working actions.

### Decoder modes

- **FR-DEC-001:** Default mode MUST be **Auto**.
- **FR-DEC-002:** Auto MUST prefer an efficient supported hardware path and use a tested fallback only when available.
- **FR-DEC-003:** The app MUST expose the active decoder name/type in diagnostics.
- **FR-DEC-004:** Manual Hardware or Software choice MAY be provided per item and globally for troubleshooting.
- **FR-DEC-005:** Decoder fallback MUST preserve the requested position when technically possible.
- **FR-DEC-006:** Unsupported software fallback MUST produce an error, not a false success state.
- **FR-DEC-007:** The release MUST publish a versioned, evidence-based support matrix.

### Video

- **FR-VID-001:** Video MUST support fit, crop/zoom, and fill only with clear aspect-ratio behavior.
- **FR-VID-002:** Manual and platform-appropriate automatic PiP MUST be tested.
- **FR-VID-003:** Video MUST support speed control for ranges validated by the decoder.
- **FR-VID-004:** The app SHOULD support brightness and volume gestures with accessibility alternatives and an off switch.
- **FR-VID-005:** Orientation MUST respect the device, foldable/large-screen policy, and user preference.
- **FR-VID-006:** HDR playback MUST report whether HDR is preserved, tone-mapped, or unsupported.
- **FR-VID-007:** The player MUST report files that exceed hardware profile, resolution, frame-rate, or level capabilities.

### Audio

- **FR-AUD-001:** Gapless, crossfade, normalization, equalizer, bass boost, and virtualizer MUST NOT be shown as active unless connected and supported.
- **FR-AUD-002:** Audio effects MUST query actual device band count/ranges and recover when unavailable.
- **FR-AUD-003:** A sleep timer MUST use a lifecycle-safe timer and stop or pause according to user choice.
- **FR-AUD-004:** A visualizer labeled as audio-reactive MUST use real playback data with required user disclosure/permission; otherwise it must be labeled animation.
- **FR-AUD-005:** Playback speed and pitch controls MUST state whether pitch correction is active.

### Tracks and subtitles

- **FR-TRK-001:** Users MUST be able to choose embedded audio and subtitle tracks.
- **FR-TRK-002:** Track labels SHOULD show language, codec, channels, sample rate, and role where available.
- **FR-TRK-003:** Release 1 MUST support user-selected external subtitle files.
- **FR-TRK-004:** Same-name sidecar discovery MAY be added only where folder access permits it.
- **FR-TRK-005:** Subtitle offset, style, encoding failure, and enable/disable behavior SHOULD be supported.
- **FR-TRK-006:** Subtitle selection MUST persist per media item where safe.

### Library features

- **FR-META-001:** Search MUST cover title, artist, album, folder, and filename where metadata exists.
- **FR-META-002:** Playlists, favorites, recently played, most played, and continue watching MUST reflect persisted data.
- **FR-META-003:** Playlist changes MUST be transactional.
- **FR-META-004:** Deleted or inaccessible media MUST remain distinguishable from a database error.
- **FR-META-005:** Metadata defaults MUST be marked unknown rather than fabricated quality values.

### Settings

- **FR-SET-001:** Settings MUST persist using DataStore or another documented store.
- **FR-SET-002:** Every visible setting MUST change real behavior.
- **FR-SET-003:** Unsupported settings MUST be hidden or disabled with an explanation.
- **FR-SET-004:** Reset MUST distinguish UI preferences, playback history, library index, and destructive file operations.

### Security and optional vault

- **FR-SEC-001:** Release 1 MUST remove the current fake vault.
- **FR-SEC-002:** A future vault MUST satisfy Part 8 before it is enabled.
- **FR-SEC-003:** Biometric unlock MUST use `BiometricPrompt` and a cryptographic authorization flow.
- **FR-SEC-004:** The app MUST NOT store a plaintext PIN or ship a default PIN.
- **FR-SEC-005:** File encryption MUST be authenticated, interrupted-operation safe, and independently reviewed.

## 3. Non-functional requirements

### Reliability

- **NFR-REL-001:** No supported media failure may crash the process.
- **NFR-REL-002:** A failed media item must not corrupt the queue or database.
- **NFR-REL-003:** Database upgrades must use tested migrations; destructive migration is prohibited in production.
- **NFR-REL-004:** Process death and activity recreation must restore navigation and playback state appropriately.

### Performance

- **NFR-PERF-001:** Initial UI must remain responsive during scanning.
- **NFR-PERF-002:** Playback startup metrics must be measured by source and decoder type.
- **NFR-PERF-003:** 1080p AVC baseline testing must not show systematic dropped-frame or audio underrun regressions on supported devices.
- **NFR-PERF-004:** Memory must be bounded without `largeHeap`.
- **NFR-PERF-005:** Background idle work must comply with Android power restrictions.

### Privacy and security

- **NFR-PRIV-001:** Media metadata and filenames remain on-device unless the user explicitly invokes a documented network feature.
- **NFR-PRIV-002:** Permissions must be requested in context and minimized.
- **NFR-PRIV-003:** Logs and crash reports must redact local paths, URLs with secrets, and personal media names by default.
- **NFR-PRIV-004:** Backup rules must exclude secrets and non-restorable encrypted material.
- **NFR-PRIV-005:** Dependency and native library licenses must be reviewed before release.

### Compatibility and accessibility

- **NFR-COMP-001:** The minimum supported Android version must be explicitly decided and tested.
- **NFR-COMP-002:** Target SDK must meet Google Play requirements at submission time.
- **NFR-COMP-003:** Release testing must cover phone, tablet/large screen, foldable behavior where available, and representative chipsets.
- **NFR-A11Y-001:** Interactive icons require content descriptions or equivalent semantics.
- **NFR-A11Y-002:** Touch targets, contrast, text scaling, TalkBack order, and keyboard/D-pad behavior must be tested.
- **NFR-I18N-001:** User-visible strings must be Android resources.

## 4. Release 1 exit criteria

Release 1 cannot ship until:

- All P0 work in Part 11 is complete.
- The build is reproducible and release-signed.
- All tests marked Release Gate in Part 12 pass.
- No current UI makes a false encryption, biometric, decoder, HDR, resolution, or “all formats” claim.
- Play Console pre-launch testing has no unresolved blocking crash or policy issue.
- Privacy policy, Data Safety information, support contact, and permission declarations match actual behavior.

