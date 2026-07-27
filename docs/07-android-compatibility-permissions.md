# Part 7 — Android Compatibility and Permissions

## 1. Current configuration

```text
minSdk     29 (Android 10)
compileSdk 35
targetSdk  35
```

Consequences:

- Android 9 and older cannot install the APK.
- Android 10 can install, but scanner use of API 30 metadata columns is unsafe.
- Target 35 meets the requirement at the review date, but Google Play requires target API 36 for new apps and updates starting 2026-08-31.

## 2. Target support policy

Recommended proposal:

```text
minSdk     23 (Android 6) — confirm through Part 15
compileSdk 36 or current stable required by dependencies
targetSdk  36 before the August 2026 submission deadline
```

Why API 23:

- Covers the modern Android runtime-permission era.
- Aligns with the 2026 AndroidX default minimum direction.
- Removes the artificial Android 10-only floor.

Costs:

- More storage, codec, notification, background, and OEM behavior branches.
- Larger device matrix.
- Older devices may lack hardware support for modern codecs.

If the team cannot fund that testing, choose API 26 instead and state the limitation publicly. A lower `minSdk` without tests is not compatibility.

## 3. Permission matrix

| Android version | Library access strategy |
|---|---|
| API 23–28 | `READ_EXTERNAL_STORAGE` for broad legacy MediaStore access; SAF for selected documents/folders. |
| API 29–32 | Scoped-storage-compatible MediaStore/SAF; `READ_EXTERNAL_STORAGE` where required for other apps’ media. Do not rely on deprecated `_data`. |
| API 33+ | `READ_MEDIA_AUDIO` and, only when core broad video library access is justified, `READ_MEDIA_VIDEO`; SAF/photo picker for selected access. |
| API 34+ | Support partial/selected visual media access and permission changes while the app is running. |
| API 36+ | Test current selected-media behavior and target-SDK changes before release. |

For a full local video library, broad video access may be a legitimate core function, but Google Play requires a declaration explaining why a picker is insufficient. The app must still offer selected-file/folder workflows and graceful denial behavior.

## 4. Permission UX

1. Show the home/library UI before requesting broad permissions.
2. Explain why audio, video, or selected-folder access is needed.
3. Request audio and video separately when the user chooses the applicable feature.
4. Handle:
   - Granted
   - Partial/selected
   - Denied
   - Permanently denied
5. Start or retry the scan after a grant.
6. On denial, keep Open File/Open Folder workflows available.
7. Re-check permission in `onResume`; users can change it in Settings.
8. Never combine an unrelated notification request with first-run media access.

## 5. Manifest cleanup target

| Current declaration | Target decision |
|---|---|
| `READ_EXTERNAL_STORAGE maxSdk=32` | Retain only if minimum API requires it and code has matching branches. |
| `READ_MEDIA_AUDIO` | Retain for broad music library. Request in context. |
| `READ_MEDIA_VIDEO` | Retain only with approved core-use declaration; otherwise use picker/SAF. |
| `WRITE_EXTERNAL_STORAGE` | Remove unless a verified legacy branch requires it; prefer MediaStore/SAF. |
| `INTERNET` | Remove from offline release; add when real network playback exists. |
| `ACCESS_NETWORK_STATE` | Remove from offline release; add with real network behavior. |
| `ACCESS_WIFI_STATE` | Remove; network type usually does not require this for playback. |
| `FOREGROUND_SERVICE` | Retain for playback service. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Retain for media playback on applicable API levels. |
| `WAKE_LOCK` | Retain only if the player/service library needs it and behavior is tested. |
| `POST_NOTIFICATIONS` | Request only for notification behavior requiring it; do not block core local playback unnecessarily. |
| `RECEIVE_BOOT_COMPLETED` | Remove until Media3 playback resumption is implemented and required. |
| `SYSTEM_ALERT_WINDOW` | Remove. PiP does not require overlay permission. |
| `USE_BIOMETRIC` | Remove with fake vault; re-add only for a real biometric feature. |
| `USE_FINGERPRINT` | Remove; use modern biometric APIs if needed. |

## 6. Component declarations

### MainActivity

- Keep launcher activity exported.
- `ACTION_VIEW` must declare appropriate categories and data and must be handled in both `onCreate` and `onNewIntent` for `singleTask`.
- Validate MIME type from content, not only the intent string.
- Preserve URI grants for the intended duration.
- Do not hold current video only in Compose `remember`.

### PlaybackService

Target declaration follows current Media3 guidance:

- Exported as required for platform media controllers.
- `foregroundServiceType="mediaPlayback"`.
- MediaSessionService intent action.
- Platform MediaBrowser action only if compatible browsing is actually supported.
- No `BIND_NOTIFICATION_LISTENER_SERVICE` permission.

If external controllers should be restricted, use `MediaSession.Callback.onConnect()` and trusted controller information, not an unrelated service permission.

## 7. Storage behavior

- Use `content://` URIs as canonical playable locations.
- Replace `_data` with MediaStore `RELATIVE_PATH`, bucket metadata, or document metadata.
- Enumerate MediaStore external volume names on supported APIs.
- Treat removable volume removal as loss of access, not deletion of the user’s metadata.
- Persist SAF URI permissions after explicit folder/document selection.
- Handle provider implementations that omit optional columns.
- Never assume MediaStore MIME type is accurate; probe at playback when necessary.

## 8. Device and form-factor compatibility

Installation compatibility is different from playback compatibility.

Test:

- ARM64 phones as primary.
- 32-bit ARM only if the selected native engine still supports it and product data justifies it.
- x86_64 emulator for platform behavior, not codec-performance claims.
- Low-memory/Android Go representative device if supported.
- Phone portrait/landscape.
- Tablet and resizable multi-window.
- Foldable posture changes if available.
- Chromebook only if explicitly supported.
- Android TV only after TV launcher, D-pad, overscan, and MediaSession browsing work.

Do not declare required camera, telephony, fingerprint, touchscreen, or codec hardware features unless truly required; such declarations can filter Play Store availability.

## 9. Codec capability handling

At playback time:

- Inspect tracks after preparation/probing.
- Query renderer/MediaCodec support.
- Record selected decoder name, hardware/software classification where reliably known, profile/level support, and whether limits are exceeded.
- Prefer lower compatible adaptive track for streams.
- Show a decoder-specific error for local files instead of generic “cannot play.”
- Do not assume a high Android version guarantees HEVC, AV1, HDR, or 4K performance for every profile.

## 10. Current Play policy actions

- Target API 36 before the 2026-08-31 deadline.
- Complete photo/video permission declaration if retaining broad `READ_MEDIA_VIDEO`.
- Use Play App Signing.
- Complete developer verification/app registration applicable to the chosen distribution model and rollout country.
- Use internal testing and pre-launch reports before production.

## 11. References

- Android API/minimum SDK behavior: https://developer.android.com/guide/topics/manifest/uses-sdk-element
- Shared media access: https://developer.android.com/training/data-storage/shared/media
- MediaSessionService: https://developer.android.com/media/media3/session/background-playback
- Google Play target SDK deadlines: https://developer.android.com/google/play/requirements/target-sdk
- Google Play media permission policy: https://support.google.com/googleplay/android-developer/answer/16558241

