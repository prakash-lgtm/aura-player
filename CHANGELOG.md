# Changelog

## 1.0.0 - 2026-07-27

### Added

- Unified Media3 audio/video playback service and controller architecture.
- Durable queue, progress, shuffle, repeat, speed, and sleep timer.
- MediaStore and Storage Access Framework file/folder sources.
- Real album, artist, genre, folder, favorite, recent, and playlist data.
- Embedded/external subtitle and audio-track selection.
- Decoder name and hardware/software/unknown playback diagnostics.
- Android Keystore authenticated, chunked, random-access encrypted vault.
- Persisted theme settings, Room migrations/schemas, unit/migration tests, CI,
  release signing inputs, R8, backup rules, and adaptive icons.

### Changed

- Updated to compile/target API 36, Media3 1.10.1, Room 2.8.4, DataStore 1.2.1,
  Gradle 8.13, and Android Gradle Plugin 8.13.2.
- Reduced minimum Android version to API 23 with version-aware permissions.
- Replaced extension/marketing guesses with content probing and honest
  device-dependent format reporting.

### Removed

- Fake PIN/unencrypted vault implementation.
- Competing video player ownership.
- Simulated equalizer/visualizer and unused fake download stack.
- Unsupported universal-format, HW+, Dolby, 4K/8K, and security claims.

### Release status

Repository release-candidate engineering is complete. Public distribution is
blocked pending the owner-controlled checklist in
`docs/17-release-handoff-checklist.md`.
