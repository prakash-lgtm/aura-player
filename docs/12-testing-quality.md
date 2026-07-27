# Part 12 — Testing and Quality Strategy

## 1. Quality model

Playback quality has five independent dimensions:

1. Installation/platform compatibility.
2. Input/container parsing.
3. Codec/profile decoding.
4. Rendering/output correctness and performance.
5. Lifecycle, user data, and control correctness.

A single successfully played MP4 on one phone proves none of the broader claims.

## 2. Automated test layers

### Unit tests

Required:

- Permission state reducer.
- MediaStore row mapping for each API/optional-column set.
- Stable media ID generation.
- Full/incremental scan reconciliation.
- Queue/shuffle/repeat transitions.
- Resume/play-count/completion thresholds.
- Decoder fallback policy and retry bounds.
- Typed error mapping.
- Subtitle sidecar matching.
- Settings serialization/defaults.
- Playlist ordering and unavailable item behavior.
- Redaction helpers.

Use fake clocks, dispatchers, repositories, player events, and content rows.

### Room tests

- DAO queries.
- Playlist transactions.
- User state preservation during rescan.
- Missing/detached source behavior.
- Migrations from every released schema.
- Foreign key and reorder constraints.
- Database backup/restore policy where applicable.

### Instrumented tests

- Runtime permission launch/results.
- ContentResolver with test providers and revoked URI grants.
- MediaSessionService lifecycle.
- MediaController reconnection.
- Notification and media buttons.
- Activity recreation/process-death scenarios.
- PiP transitions.
- PlayerView surface attach/detach.
- SAF file/folder selection.
- Incoming intent handling.
- Accessibility semantics where automatable.

### UI tests

- Empty/partial/full/error library states.
- Search/filter/sort.
- Queue creation from filtered library.
- Track/subtitle/decoder sheets.
- Settings persistence.
- Large text and common screen sizes.
- TalkBack manual script plus Compose semantic assertions.

## 3. Android/API matrix

Use emulators for deterministic platform flows and physical devices for codecs/performance.

Minimum release matrix:

| API | Primary purpose |
|---|---|
| Chosen minimum (23 or 26) | Legacy permissions/storage and old codec behavior. |
| 28 | Pre-scoped-storage legacy branch if supported. |
| 29 | Android 10 scanner/API regression. |
| 30 | New MediaStore metadata boundary. |
| 32 | Last pre-granular-media permission behavior. |
| 33 | `READ_MEDIA_*` and notification behavior. |
| 34 | Partial visual media access and modern foreground behavior. |
| 35 | Current deployed-device behavior. |
| 36 | Submission target and current behavior changes. |

Remove rows below the final minimum but do not skip boundary APIs.

## 4. Physical device categories

At least:

- Recent flagship ARM64 chipset.
- Mid-range ARM64 device.
- Older/low-memory supported device.
- At least two different silicon vendors.
- At least two OEM Android implementations.
- Device with HEVC Main 10/HDR display if HDR is claimed.
- Device with AV1 hardware decode and one without it.
- Tablet/large screen.
- Foldable if explicitly supported.
- Android Go if explicitly supported.

Native engine ABI tests cover every packaged ABI. Emulator success is not evidence of hardware decode performance.

## 5. Versioned media corpus

Store only redistributable/generated samples or scripts that generate them. For restricted samples, store hashes and secure retrieval instructions, not copyrighted media in Git.

Each manifest record contains:

```text
sampleId
source/license
sha256
fileSize
container
video codec/profile/level/bit depth/chroma/HDR/resolution/fps/bitrate
audio codec/profile/channels/sample rate/bitrate
subtitle formats
duration
expected seek behavior
expected support tier
notes
```

### Core video matrix

- MP4 + AVC Baseline/Main/High at SD/720p/1080p.
- MP4 + HEVC Main/Main10.
- MKV + AVC/HEVC.
- WebM + VP9/AV1 where applicable.
- 24/30/60 fps.
- Variable frame rate.
- Portrait/rotated metadata.
- 8-bit and 10-bit.
- HDR10/HDR10+/Dolby Vision only for approved claims.
- Multiple audio and subtitle tracks.
- Long duration and large file offsets.

### Core audio matrix

- MP3 CBR/VBR.
- AAC-LC/HE-AAC in M4A/ADTS.
- FLAC common depths/sample rates.
- WAV PCM variants.
- Ogg Vorbis/Opus.
- ALAC where targeted.
- Multichannel AC-3/E-AC-3 where targeted.
- Corrupt/truncated metadata and missing duration.

### Subtitle matrix

- Embedded and external SRT.
- ASS/SSA styling.
- WebVTT.
- TTML.
- UTF-8 and selected legacy encoding cases if supported.
- Right-to-left and complex scripts.
- Long lines, overlaps, malformed timestamps, very large subtitle files.

### Negative/security corpus

- Truncated files.
- Wrong extension/MIME.
- Unsupported codec in supported container.
- Extreme dimensions/metadata.
- Malformed container indexes.
- Zero-byte file.
- URI that throws midway.
- Revoked permission.
- HTTP redirect/timeout/invalid certificate for later network release.
- Known parser/decoder regression samples retained under appropriate access.

## 6. Result recording

For each playback run record:

- App/build/version and commit.
- Device model, Android build, chipset.
- Engine and version.
- Decoder name and hardware/software classification.
- Preparation result and startup time.
- Seek results.
- Dropped frames/audio underruns.
- HDR/output mode.
- Track/subtitle correctness.
- Thermal/battery notes for stress cases.
- Typed error code on failure.

Automate result export in internal/diagnostic builds with user media names and paths redacted.

## 7. Initial performance budgets

These are starting budgets and must be calibrated per release-gate device:

- No main-thread disk/provider scan.
- No ANR in a 10,000-item library test.
- Local common-format playback start p95 ≤ 1.5 seconds on the designated mid-range device.
- Indexed MP4/MKV seek response p95 ≤ 1 second for corpus cases expected to seek.
- No systematic dropped-frame warning during 20 minutes of supported 1080p AVC hardware playback.
- Memory remains within normal heap without `largeHeap`.
- Twenty queue transitions do not leak player/surface/activity instances.
- Background audio survives the documented lifecycle and power-management test window.

Software 4K/8K performance is measured, not guaranteed by these budgets.

## 8. Lifecycle scenario matrix

For audio and video as applicable:

- Rotate/reconfigure.
- Home and return.
- Screen lock/unlock.
- Incoming call/audio focus loss.
- Headphones unplugged.
- Bluetooth disconnect/reconnect.
- Enter/exit PiP.
- Swipe app from recents.
- Service killed/restarted by system.
- Low-memory process death.
- Storage volume removed.
- Permission revoked in Settings.
- Queue item deleted while playing.
- App updated with active history/database.

Expected behavior must be specified per scenario before test automation.

## 9. Security and privacy testing

- APK signer and debuggable flag verification.
- Exported component/intent fuzzing.
- Permission inventory versus feature inventory.
- Backup rule inspection.
- Cleartext network disabled in network-enabled release.
- Log scan for filenames, raw URIs, credentials, tokens, and PINs.
- Dependency/native vulnerability scan.
- Secret scan.
- Malformed media/subtitle regression.
- Vault-specific cryptographic/file interruption testing only if vault development is approved.

## 10. Release gates

Blocking:

- Any reproducible crash/ANR in required core corpus or standard flow.
- Data loss or destructive migration.
- Fake security/format claim.
- Infinite playback retry.
- Release signed with debug/uncontrolled key.
- Missing privacy/permission declaration.
- Required corpus failure in Guaranteed tier.
- P0 accessibility blocker preventing core playback.
- Unresolved critical/high exploitable vulnerability without approved mitigation.

Non-blocking only with documented decision:

- Best-effort legacy format failure.
- Device-dependent codec failure with correct error/fallback.
- Minor visual issue not affecting control or accessibility.

## 11. CI pipeline

On every pull request:

1. Formatting/static analysis.
2. Unit tests.
3. Room migration tests.
4. Debug build.
5. Lint.
6. Dependency/secret scan.

On main/nightly:

1. Instrumented API boundary tests.
2. Core media corpus emulator/device-farm subset.
3. Baseline/profile/performance regression.
4. Release artifact build and signing dry run where secrets permit.

Before release:

1. Full physical-device corpus.
2. Google Play internal testing/pre-launch report.
3. Accessibility/manual scenario suite.
4. Signer, SBOM/dependency, privacy, and store-listing verification.

## 12. How a “99%” claim would be calculated

If the business insists on a percentage:

```text
percentage =
  weighted successful combinations
  / weighted tested combinations
  × 100
```

The publication must state:

- Corpus version and size.
- Weighting method.
- Device/API matrix.
- Whether success requires correct seeking, audio, subtitles, and performance.
- Excluded DRM/proprietary/corrupt cases.
- App version and decoder mode.

Without this disclosure, the percentage is rejected.

