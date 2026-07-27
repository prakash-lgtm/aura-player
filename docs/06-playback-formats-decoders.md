# Part 6 — Playback, Formats, and Decoder Strategy

> Implementation update: AuraPlayer now uses Media3 1.10.1, one
> service-owned player, decoder fallback, and actual decoder diagnostics. No
> bundled VLC/FFmpeg software-video engine has been added. See
> [Part 16](16-implementation-completion-report.md) for the verified state.

## 1. Why “format support” needs precise language

A media file is a stack:

```text
Input/source → container/demuxer → video/audio/subtitle tracks → decoder → renderer/output
```

Examples:

- `movie.mkv` may contain HEVC Main 10 video, DTS-HD audio, and ASS subtitles.
- `clip.mp4` may contain AVC video and AAC audio, or AV1 video and Opus audio.
- Two files with the same extension can require different decoders.

Support must be recorded for the complete combination. Scanning a MIME type does not prove it can be decoded.

## 2. Original engine behavior (pre-repair baseline)

The Android source uses Media3 1.2.1.

- The audio controller builds ExoPlayer with `EXTENSION_RENDERER_MODE_PREFER`.
- The video screen enables decoder fallback and uses Media3 extractors.
- No Media3 software decoder extension or VLC/FFmpeg-based video engine is included.
- “Prefer extension” therefore has no added renderer to prefer.
- Platform `MediaCodec` availability varies by device.
- The MIME allowlists in `MediaScannerManager` are not applied during scanning or playback.

Current support is therefore: **Media3 containers plus codecs that the particular Android device can decode**, not “99%.”

## 3. HW, HW+, and SW terminology

“HW” and “HW+” are not Android standards. They are known from players such as MX Player:

- **HW** commonly means playback through the stock Android media framework.
- **HW+** in MX Player means its own media framework/demuxing with hardware decoding.
- **SW** means CPU/software decoding.

Media3/ExoPlayer already uses its own extraction/playback pipeline and normally sends supported compressed tracks to Android `MediaCodec`. It is conceptually closer to an app-managed hardware path than a simple stock-framework “HW” label.

AuraPlayer should use clear names:

| AuraPlayer mode | Meaning |
|---|---|
| **Auto (default)** | Probe capabilities, prefer an efficient hardware decoder, use a tested fallback if available. |
| **Hardware** | App-managed demuxing with platform hardware-accelerated `MediaCodec` where selectable. |
| **Software** | Bundled, licensed software decoder path; higher CPU/battery use and possible thermal limits. |
| **Compatibility** | Optional conservative path for known device/decoder problems; exact behavior must be documented. |

If the UI uses “HW+”, Help must define it as AuraPlayer terminology and must not imply equivalence to another product’s implementation.

## 4. Engine strategies

### Strategy A — Media3 and platform codecs

Advantages:

- Best Android MediaSession, lifecycle, streaming, DRM, and platform integration.
- Smaller app.
- Kotlin/Java-first maintenance.
- Good common-format support.

Limitations:

- Sample codec support varies by device.
- AVI/legacy/proprietary combinations may not demux or decode.
- DTS/TrueHD/VC-1 and unusual profiles cannot be broadly promised.

Suitable for the focused Release 1 with honest support wording.

### Strategy B — Media3 plus bundled Media3 decoder extensions

Potential extensions include AV1, VP9, Opus, FLAC, and FFmpeg audio, depending on the current Media3 version and build requirements.

Advantages:

- Keeps Media3 architecture.
- Adds targeted fallbacks.

Limitations:

- Several extensions require native builds.
- FFmpeg extension coverage is configurable and is not automatically a universal video decoder.
- Increases ABI, size, licensing, and test work.

Recommended when the test corpus identifies specific missing codecs.

### Strategy C — libVLC as primary engine

Advantages:

- Broad demuxer and software codec coverage similar to VLC.
- Hardware and software decode paths.
- Mature handling of many legacy formats.

Limitations:

- Native binaries and significant app size.
- License notice/source-relocation obligations must be reviewed for the exact artifact.
- MediaSession/Compose integration and state adaptation require work.
- Different error, track, surface, and lifecycle APIs.
- Device/OEM testing remains necessary; “plays everything” is still false.

This is the strongest candidate if broad VLC-like compatibility is the product’s central differentiator.

### Strategy D — Media3 primary with libVLC fallback

Advantages:

- Media3 for common modern content.
- Broad fallback for unsupported inputs.

Limitations:

- Two engines, two state machines, duplicate defects, larger binary, more test cases.
- Track IDs, seek behavior, audio effects, surfaces, subtitles, and MediaSession must be normalized.
- Seamless fallback is difficult.

Do not adopt this hybrid without a time-boxed engineering spike and Part 15 decision.

## 5. Recommended staged decision

1. Repair and release a Media3-first core.
2. Build a versioned corpus of media that matters to target users.
3. Measure unsupported combinations and device failures.
4. Spike Media3 extensions and libVLC on the same corpus and representative devices.
5. Compare compatibility, startup time, seeking, battery, thermal behavior, APK size, crash rate, licensing, and maintenance.
6. Record the selected broad-format architecture in Part 15.

Adding format names to a Kotlin set is not part of this decision.

## 6. Input/source support policy

| Input | Current | Release 1 target | Later |
|---|---|---|---|
| MediaStore `content://` audio/video | Partial | Required | — |
| Storage Access Framework file | Missing | Required | — |
| Selected folder tree | Missing | Required | — |
| Incoming `ACTION_VIEW` URI | Advertised but ignored | Required | — |
| HTTPS progressive URL | No user flow | Optional/deferred | Candidate |
| HLS | Dependency only | Deferred unless explicitly prioritized | Candidate |
| DASH | Dependency only | Deferred unless explicitly prioritized | Candidate |
| RTSP | No dependency/flow | No | Candidate |
| SMB/NFS/FTP | No | No | Separate security feature |
| DVD/Blu-ray ISO/menu | No | No | Engine-dependent research |
| YouTube/service page URL | No | No | Rejected unless official authorized API provides playback |

## 7. Container baseline

Media3 documents progressive support for MP4/M4A/FMP4, WebM, Matroska, MP3, Ogg, WAV, MPEG-TS, MPEG-PS, FLV, ADTS, FLAC, and AMR, subject to contained codec support and format-specific limits. Release testing must verify the pinned Media3 version.

Proposed classification:

| Container/family | Release 1 policy |
|---|---|
| MP4/M4A/FMP4 | Core test set |
| Matroska/MKV/WebM | Core test set |
| MP3/ADTS/FLAC/Ogg/WAV/AMR | Core audio test set |
| MPEG-TS/MPEG-PS | Extended test set |
| FLV | Extended; seeking limitations must be shown |
| AVI/ASF/WMV/Real/legacy containers | Unsupported unless chosen engine and corpus prove support |
| ISO/disc structures | Out of Release 1 |
| Unknown/renamed extension | Probe safely; no guarantee |

## 8. Codec baseline

### Video corpus categories

- AVC/H.264: Baseline/Main/High, multiple levels, 8-bit, common frame rates.
- HEVC/H.265: Main and Main 10; SDR/HDR where devices support them.
- VP9: Profiles and 8/10-bit cases.
- AV1: Main profile cases across hardware and optional software support.
- MPEG-2 and MPEG-4 Part 2 for legacy coverage research.
- VC-1/WMV only if the selected broad-format engine supports it legally and reliably.

### Audio corpus categories

- AAC-LC and HE-AAC.
- MP3.
- Opus and Vorbis.
- FLAC and PCM/WAV.
- AC-3 and E-AC-3 where licensed/platform-supported.
- ALAC.
- DTS/DTS-HD and TrueHD only after licensing, passthrough, and decoder decisions.
- WMA/APE/Musepack and other legacy codecs only under a broad-format engine support tier.

The application must not fabricate bitrate, sample rate, bit depth, lossless, or Hi-Res metadata when it is unknown. Current entity defaults such as `320 kbps`, `44.1 kHz`, and `16 bit` must become nullable/unknown.

## 9. Subtitle support

### Release 1 required

- Embedded WebVTT/TTML/CEA formats as available through Media3/container.
- Embedded SubRip/ASS where container/engine supports it.
- User-selected `.srt`, `.ass`/`.ssa`, `.vtt`, and `.ttml` sidecar files supported by the engine.
- Language/label selection.
- On/off and style controls.
- Encoding and parse error reporting.

### Sidecar discovery

Automatic same-folder discovery requires folder/document access. It must:

- Match normalized base filename.
- Support language suffixes such as `movie.en.srt`.
- Avoid scanning arbitrary directories outside granted access.
- Never claim success until the sidecar is actually attached to the media item.

## 10. HDR, resolution, and high frame rate

“4K,” “8K,” “HDR,” and “60 FPS” are not standalone support guarantees.

For every tested video record:

- Width/height.
- Frame rate.
- Codec/profile/level.
- Bit depth and chroma.
- HDR type and color transfer.
- Bitrate.
- Selected decoder.
- Whether rendering preserved HDR, tone-mapped, dropped frames, or failed.

Software decoding of 4K/8K may be thermally or computationally infeasible even when the codec parser supports it. Hardware support depends on the device.

## 11. DRM and encrypted content

- Widevine/ClearKey support is a separate licensed stream integration, not a generic file-decoding feature.
- Files from subscription applications may be encrypted and inaccessible.
- AuraPlayer must not bypass DRM or extract keys.
- Unsupported encrypted content gets a specific rights/DRM message rather than “corrupt video.”

## 12. Custom extensions and codec packs

The approved model is:

- Bundle reviewed decoder code in the app/AAB or approved Play-delivered feature module.
- Sign all releases through the controlled release process.
- Pin versions and retain license notices/source obligations.

The app must not download and execute DEX, JAR, `.so`, or arbitrary native codec packs from a website. Google Play restricts downloading executable code from outside its update mechanism. Data-only profiles or subtitle files are different and must still be validated.

## 13. Support tiers

| Tier | Meaning |
|---|---|
| **Guaranteed** | Passes all required corpus samples on every supported release-gate device/configuration. |
| **Device-dependent** | Container is supported but decoder capability depends on the Android device. App detects and reports it. |
| **Best effort** | Passes some tested combinations but has documented limitations. |
| **Unsupported** | Known not to work or outside scope. |

Marketing must derive claims from these tiers.

## 14. References

- Android Media3 supported formats: https://developer.android.com/media/media3/exoplayer/supported-formats
- Android Media3 releases: https://developer.android.com/jetpack/androidx/releases/media3
- MX Player explanation of HW versus HW+: https://support.mxplayer.in/support/solutions/articles/43000608821-what-are-the-differences-between-hw-and-hw-
- VideoLAN Android/VLC capability overview: https://www.videolan.org/vlc/download-android.html
- Google Play device/network abuse policy: https://support.google.com/googleplay/android-developer/answer/16559646
