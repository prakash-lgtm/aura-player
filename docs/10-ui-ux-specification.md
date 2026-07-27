# Part 10 — UI/UX Specification

## 1. Navigation model

Release 1 bottom navigation:

1. **Home**
2. **Library**
3. **Playlists**
4. **Settings**

The current Vault destination is removed until Part 8 is complete.

Transient/full-screen destinations:

- Audio Now Playing
- Video Player
- Queue
- Media Details/Diagnostics
- Decoder/Track Selection
- Subtitle Selection/Style
- Folder/File Picker through Android system UI

The mini player appears only when a playable current item exists.

## 2. Home

### Content

- Continue Watching
- Recently Played
- Favorites
- Recently Added
- Most Played

Sections with no data are omitted. If the library is empty, show a permission-aware empty state:

- Grant audio access
- Grant video access
- Open file
- Add folder
- Retry scan

Do not start an invisible scan before permission resolves.

### Scan status

- Initial indexing indicator with accessible progress/state.
- Pull-to-refresh or action button for manual reconciliation.
- Completion summary.
- Errors remain visible long enough to read and offer remediation.

The current Snackbar implementation dismisses without showing the message and must be replaced.

## 3. Library

Tabs or filters:

- Songs
- Videos
- Albums
- Artists
- Genres
- Folders/Sources

Behavior:

- Search state survives navigation.
- Search works against the applicable metadata.
- Sort and filter choices persist.
- Selecting an audio item starts a queue based on the current filtered/sorted list unless the user chooses Play Only.
- Selecting a video starts it and preserves the browsed list for next/previous if that feature is enabled.
- Unavailable items are visually distinct and offer Locate/Remove/Details.
- Long press or overflow provides Favorite, Add to playlist, Details, and safe file actions.

## 4. Audio player

Required elements:

- Artwork or accessible fallback.
- Title, artist, album.
- Progress and buffered state where applicable.
- Play/pause, previous, next.
- Shuffle and repeat with clear selected state.
- Queue.
- Speed.
- Sleep timer after implementation.
- Output route information where available.
- Format/decoder details through a secondary sheet, not unverified badges.

Do not label an item “Hi-Res” or “Lossless” from default metadata. Show values only after trusted metadata/probe.

### Equalizer

- Hide when unsupported or present an explanation.
- Query real band count/range.
- Enable/disable state persists.
- Presets are implemented transformations, not inert chips.
- Effects apply to the active audio session and recover after player recreation.

## 5. Video player

### Overlay

- Back/title bar.
- Play/pause and ±10-second seek.
- Seek slider and current/total time.
- Audio track.
- Subtitle track and external subtitle picker.
- Decoder mode/details.
- Speed.
- Aspect/resize mode.
- PiP.
- Lock controls.

### Gestures

Optional gestures:

- Double tap left/right to seek.
- Vertical brightness and volume gestures after explicit settings.
- Single tap to show/hide controls.

Requirements:

- On-screen alternative for every gesture.
- Tutorial shown once and dismissible.
- Lock mode has an obvious accessible unlock control.
- Gesture regions account for system navigation.

### Orientation and PiP

- Do not force landscape unconditionally.
- Respect source orientation, sensor, foldable/large screen, and user setting.
- Enter/exit PiP preserves playback and controls.
- Leaving video outside PiP follows the user’s background-video preference.
- Activity recreation does not lose the media ID or produce a blank screen.

## 6. Track and decoder selection

### Track sheet

Audio rows show, when available:

- Language/label
- Codec
- Channels
- Sample rate
- Selected state

Subtitle rows show:

- Off
- Embedded tracks
- Attached external tracks
- Add subtitle file
- Language/label/format

### Decoder sheet

Default display:

```text
Mode: Auto
Active decoder: Hardware / Software / Unknown
Engine: Media3 (version)
Decoder: device decoder name
```

Advanced details may show:

- Container
- Video/audio codec, profile, level
- Resolution/frame rate/bit depth/HDR
- Support classification
- Last failure and fallback result

Manual choices unavailable on a device are disabled with an explanation.

## 7. Error experiences

| Error | User-facing action |
|---|---|
| Permission denied | Explain limited behavior; Grant/Open File/Open Folder. |
| URI access lost | Locate again or remove unavailable entry. |
| File missing | Rescan, locate, remove record. |
| Unsupported container | Show detected container and supported input guidance. |
| Unsupported codec/profile | Show affected track, try approved software fallback, open diagnostics. |
| Exceeds device capability | Suggest Auto/software mode if viable or a lower-quality source. |
| Corrupt media | Stop retrying; report parse/decode location safely. |
| DRM/encrypted | Explain that rights-protected content needs its authorized app/service. |
| Network error | Retry with bounded behavior; show offline/HTTP/timeout distinction. |

Never rename a failure “Optimizing playback” while retrying endlessly.

## 8. First-run flow

```mermaid
flowchart TD
    A[Open AuraPlayer] --> B[Explain local-first behavior]
    B --> C{User choice}
    C -->|Music library| D[Request audio access]
    C -->|Video library| E[Request video access]
    C -->|Selected content| F[Open file or folder picker]
    C -->|Not now| G[Permission-free empty library]
    D --> H[Scan granted sources]
    E --> H
    F --> H
    H --> I[Show library and scan summary]
```

No vault, notification, or unrelated permission appears in this flow.

## 9. Settings

Only implemented settings are visible.

Release 1 groups:

- Appearance
- Library and sources
- Playback
- Video
- Audio/subtitles
- Notifications/background playback
- Privacy and diagnostics
- About/licenses

Examples of invalid current behavior:

- A Dark Mode switch that does not control `AuraPlayerTheme`.
- A Wi-Fi download switch with no downloader.
- Crossfade/normalization switches with no player behavior.
- PIN protection without an authentication layer.

## 10. Accessibility

- Every icon-only control has a content description/semantic label.
- Selected/disabled states are announced.
- Minimum touch target is 48 dp unless platform guidance explicitly differs.
- Text supports system font scaling without clipping.
- TalkBack order follows visual/action order.
- Time sliders expose range and adjustment actions.
- Video controls remain accessible when auto-hide is enabled.
- Color is not the only status signal.
- Contrast is tested in light, dark, and high-contrast contexts.
- Keyboard/D-pad focus is logical on large-screen/TV-capable builds.

## 11. Localization

- Move all user-facing strings to resources.
- Avoid concatenating translated clauses.
- Use locale-aware duration, date, and number formatting.
- Support right-to-left layout where Android Compose components permit it.
- Format/language names use standardized display names where possible.

## 12. Relationship to `web_preview`

The HTML preview is not authoritative. Its mobile frame, fake media, AI Smart tab, 4K/8K labels, random visualizer, and AES vault message are excluded unless separately specified and implemented here.

