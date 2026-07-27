# Part 9 — Data and Storage Design

## 1. Current data model

Room database `aura_db`, schema version 3, contains:

- `media_items`
- `playlists`
- `playlist_media_cross_ref`
- `downloads`
- `vault_items`

Current risks:

- `fallbackToDestructiveMigration()` erases data when a migration is missing.
- MediaStore numeric IDs are not namespaced by storage volume.
- Refresh upserts but never reconciles deleted/inaccessible media.
- `folderPath` currently receives the deprecated full `_data` value, not a reliable folder abstraction.
- Track/format metadata is flattened into the media item.
- `bitrateKbps=320`, `sampleRateHz=44100`, and `bitDepth=16` fabricate quality when unknown.
- Playlist cross references have no declared foreign keys.
- Download/vault records exist without working feature implementations.
- History, play count, and resume state share the scanned record, making reconciliation harder.

## 2. Design principles

1. Treat the media index as rebuildable.
2. Treat user state—favorites, playlists, history, resume, selected tracks—as durable.
3. Never erase user state because a removable volume is temporarily absent.
4. Represent unknown metadata as null/unknown.
5. Namespace identifiers by source and volume.
6. Use tested migrations for every production schema change.
7. Store URIs and provider identifiers; do not depend on direct filesystem paths.

## 3. Proposed logical schema

Exact Room entities may differ, but these concepts must remain separated.

### `media_source`

Represents an indexable source:

```text
sourceId              stable app ID
type                  MEDIASTORE_VOLUME | SAF_TREE | EXTERNAL_URI
authorityOrVolume     provider authority or MediaStore volume
rootUri               nullable persisted tree URI
displayName
accessState            AVAILABLE | DETACHED | REVOKED
lastScanGeneration     nullable
lastScannedAt
```

### `media_item`

Rebuildable media identity and metadata:

```text
mediaId               stable namespaced ID
sourceId
providerItemId        nullable
contentUri
documentId            nullable
displayName
title                 nullable
artist                nullable
album                 nullable
genre                 nullable
mimeType              nullable
container             nullable
mediaKind             AUDIO | VIDEO | UNKNOWN
durationMs            nullable
sizeBytes             nullable
dateAddedMs           nullable
dateModifiedMs        nullable
relativePath          nullable
bucketName            nullable
width/height          nullable
availability          AVAILABLE | MISSING | ACCESS_REVOKED | UNSUPPORTED
scanToken
```

Do not use MIME suffix as the authoritative format.

### `media_track`

Optional persisted probe/diagnostic data:

```text
trackId
mediaId
type                   VIDEO | AUDIO | TEXT
codecMime/codecs
language/label
channels/sampleRate
width/height/frameRate
bitrate
profile/level
bitDepth
hdrType
lastProbedEngineVersion
```

Do not eagerly probe every large library item unless performance measurements justify it. Tracks may be populated after playback preparation or an explicit details request.

### `user_media_state`

Durable state independent of rescanning:

```text
mediaId
isFavorite
lastPositionMs
lastPlayedAt
playCount
completionState
preferredAudioLanguage/trackFingerprint
preferredSubtitleLanguage/trackFingerprint
subtitleEnabled
decoderOverride
```

A resilient identity/fingerprint strategy is needed when a provider changes its item ID. At minimum, keep source/document identity and a cautious metadata fingerprint; never merge two items solely by filename.

### `playlist` and `playlist_item`

```text
playlist:
  playlistId, name, description, createdAt, modifiedAt, sortOrder

playlist_item:
  playlistId, entryId, mediaId or externalUri reference, position, addedAt
```

Use foreign keys where appropriate. Define behavior when media is missing: retain the playlist entry and display it as unavailable rather than silently deleting it.

### `external_subtitle`

```text
subtitleId
mediaId
uri
displayName
language
mimeType
isUserSelected
accessState
```

Persist URI permission only when Android allows it.

### Removed/quarantined tables

- Remove `downloads` until the feature has an approved design, or keep migrations but remove UI.
- Remove/quarantine `vault_items` until Part 8 is implemented. Do not migrate fake selections as encrypted content.

## 4. Stable media IDs

Examples:

```text
mediastore:<volume>:audio:<providerId>
mediastore:<volume>:video:<providerId>
saf:<sourceId>:<documentId>
external:<normalized-uri-hash>
```

Hashes are identifiers, not security controls. Avoid logging raw URIs.

## 5. Scan algorithm

### Full scan

1. Generate a scan token.
2. Enumerate available sources.
3. Query only columns supported on the current API/provider.
4. Read cursor values defensively using optional-column helpers.
5. Convert rows to nullable domain metadata.
6. Upsert in batches inside bounded transactions.
7. Mark seen records with the token.
8. After a successful source scan, mark unseen source records missing or remove only the rebuildable row according to retention policy.
9. Preserve `user_media_state` and playlist entries.
10. Store source generation/version and completion status.

Do not mark records missing after a permission error, provider crash, detached volume, or canceled scan.

### Incremental scan

Use MediaStore generation/version where supported. A ContentObserver may prompt debounced reconciliation but must not trigger a full scan storm.

### Error reporting

Scan result includes:

```text
sourcesAttempted
sourcesSucceeded
itemsAdded
itemsUpdated
itemsUnavailable
duration
warnings[]
fatalError?
```

The UI displays a concise result with an optional diagnostic detail screen.

## 6. MediaStore projection rules

- API-gate `GENRE`, `BITRATE`, and other newer columns.
- Do not include an unsupported column in the query projection.
- Use `getColumnIndex`, not `getColumnIndexOrThrow`, for provider-optional metadata.
- Keep stable essential columns minimal.
- Use `RELATIVE_PATH`/bucket metadata where available.
- Use ContentResolver streams/file descriptors for playback and inspection.
- Filter by duration only if it is an explicit user setting; the current one-minute audio exclusion must not silently hide files.

## 7. Settings storage

Use Preferences DataStore initially with typed repository access.

Suggested keys:

```text
themeMode
dynamicColor
decoderModeDefault
resumeBehavior
videoOrientationPolicy
gestureControlsEnabled
subtitleStyle
preferredAudioLanguages
preferredSubtitleLanguages
scanShortAudio
notificationBehavior
sleepTimerEndBehavior
diagnosticLoggingOptIn
```

Do not add a setting until code consumes it and tests its effect.

## 8. Playback progress writes

- Update in memory frequently for UI.
- Persist at a bounded interval such as every 5–15 seconds while playing.
- Always flush on pause, media transition, stop, service shutdown, and playback completion where possible.
- Increment play count based on a documented threshold, not every progress update.
- Mark complete using a duration-aware threshold.
- Avoid writing unknown/negative duration or position.

## 9. Database migrations

Production rules:

- `exportSchema = true`.
- Commit exported schemas.
- Write explicit migrations.
- Test migration from every supported production version to current.
- Never use destructive fallback in release.
- A debug-only destructive fallback may be allowed only in a dedicated developer build type.
- Back up/restore compatibility must be considered when fields reference provider URIs.

## 10. Deletion and file mutation

Deleting a library row is not deleting the underlying file.

Separate commands:

- Remove from AuraPlayer index.
- Forget history/preferences.
- Remove from playlist.
- Trash/delete underlying media using Android’s user-confirmed API.
- Export/copy to a user-selected destination.

Every destructive file operation shows the exact item count and scope. Batch operations use MediaStore requests or SAF permissions and report partial completion.

## 11. Data acceptance criteria

- A 10,000-item synthetic/provider test scan does not block the main thread.
- Unmounting an SD card does not erase playlists or favorites.
- Deleting a file externally makes it unavailable after reconciliation.
- Android 10 scanning does not reference API 30-only columns.
- Unknown bitrate/sample rate/bit depth appears as unknown.
- All supported production schema migrations pass automated tests.

