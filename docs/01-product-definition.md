# Part 1 — Product Definition

## 1. Product name

**Working name:** AuraPlayer  
**Product type:** Native Android local and network-capable audio/video player  
**Current package name:** `com.auraplayer.app`

The name and package are provisional until ownership, signing, store listing, and trademark checks are completed.

## 2. Product statement

AuraPlayer should be a trustworthy Android media player that:

- Finds audio and video the user has authorized the app to access.
- Plays common media reliably using efficient device hardware when possible.
- Falls back gracefully when hardware decoding is unsuitable and a bundled, licensed decoder is available.
- Clearly reports unsupported, corrupt, encrypted, or rights-restricted content.
- Supports background audio, picture-in-picture video, playlists, subtitles, audio-track selection, and resume.
- Does not upload, analyze, rename, move, hide, delete, or encrypt user media without an explicit user action.

AuraPlayer is not currently this finished product. The checked-in source is an early prototype described in [Part 2](02-current-state.md).

## 3. Product promise

The production promise should be:

> “Reliable playback for a broad, tested range of Android media formats, with automatic hardware/software decoder selection and clear compatibility information.”

The following promise is **REJECTED** until objectively proven:

> “Plays anything” or “supports 99% of all formats.”

There is no universal list called “all formats.” Playback depends on at least:

- Input source: local file, `content://` URI, HTTP URL, HLS, DASH, SMB, ISO, or another source.
- Container: MP4, Matroska/MKV, WebM, MPEG-TS, AVI, Ogg, and others.
- Video codec and profile: AVC/H.264, HEVC/H.265, AV1, VP9, MPEG-2, VC-1, and others.
- Audio codec: AAC, MP3, Opus, Vorbis, AC-3, E-AC-3, DTS, TrueHD, FLAC, and others.
- Resolution, frame rate, bit depth, chroma format, HDR mode, bitrate, and encryption.
- Decoder availability and behavior on the specific chipset and Android build.

A file extension such as `.mkv` or `.mp4` describes or suggests a container. It does not guarantee the codecs inside it.

## 4. What “own extension” can mean

The current project has no AuraPlayer plugin system, custom media extension, browser extension, or downloadable codec pack.

The term must be clarified before development:

1. **Filename extension:** A renamed file such as `.aur` may still contain an ordinary MP4 or Matroska stream. Safe content sniffing may identify it.
2. **Decoder extension:** A bundled native decoder module can add codecs. It must ship through the approved app distribution channel and comply with licensing and Google Play policy.
3. **App plugin:** Downloading executable plugins at runtime introduces security and Play policy risk and is not part of the target design.
4. **Proprietary or encrypted media:** AuraPlayer cannot promise playback without a legal format specification, authorized decryption mechanism, and required keys.

## 5. Supported product inputs

### Release 1 target

- MediaStore audio and video authorized by the user.
- Files and folders selected through Android’s Storage Access Framework.
- `ACTION_VIEW` and `ACTION_SEND` media URIs with temporary/persisted URI permissions handled correctly.
- Direct local files exposed through safe Android content URIs.

### Later release candidates

- HTTPS progressive media URLs.
- HLS and DASH streams.
- User-authenticated network shares such as SMB, only after a separate security design.
- Cast or external playback.

### Explicit non-goals for Release 1

- YouTube or other service scraping/downloading.
- Bypassing DRM, subscriptions, geographic restrictions, or proprietary encryption.
- Runtime download and execution of arbitrary codec/plugin code.
- A video hosting platform, social network, or “PlayTube” clone.
- Editing or transcoding media as a core feature.
- Advertising a secure vault before real encryption is independently reviewed.

## 6. Primary users

- Users with locally stored music, recordings, movies, downloaded educational content, and personal videos.
- Users who need embedded/external subtitles and multiple audio tracks.
- Users with mixed Android devices who want a clear decoder fallback rather than silent failure.
- Privacy-conscious users who expect local media to remain on device.

## 7. Product principles

1. **Trust before feature count.** Never label a UI simulation as encryption, biometric protection, lossless playback, or codec support.
2. **Automatic by default, controllable when needed.** Use an Auto decoder mode and expose advanced selection only when troubleshooting.
3. **Explain failure.** Distinguish unsupported container, unsupported codec, resolution/profile limit, corrupt input, inaccessible URI, network failure, and DRM.
4. **Preserve the user’s files.** File mutations require confirmation, verification, and recoverable behavior where Android permits it.
5. **Measure compatibility.** A support claim comes from the media corpus and device matrix in Part 12.
6. **Android-native lifecycle.** Background playback, notifications, audio focus, PiP, storage, and permissions follow current platform guidance.
7. **Accessible and localizable.** Controls have meaningful labels; strings are resources; touch targets and contrast meet Android guidance.

## 8. Release strategy

The recommended first production release is a focused offline player:

- Reliable library scanning.
- Audio and video playback.
- Auto/hardware decoder operation for supported platform formats.
- Background audio and media notification.
- PiP video.
- Embedded and sidecar subtitles.
- Multiple audio tracks.
- Playlists, favorites, history, and resume.
- Honest compatibility/error reporting.

Downloads, network shares, a real encrypted vault, decoder packs, casting, and advanced audio processing should be delivered only after the core release meets its quality gates.

