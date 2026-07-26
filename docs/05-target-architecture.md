# Part 5 — Target Architecture

## 1. Architectural goals

The target architecture must:

- Give one component authoritative ownership of playback.
- Keep UI state separate from player, platform, database, and security state.
- Permit a broad-format engine decision without rewriting every screen.
- Handle Android process/activity lifecycle correctly.
- Make MediaStore, Storage Access Framework, and incoming intents first-class input sources.
- Support deterministic tests with fake repositories and playback engines.
- Avoid background services for work that does not need them.

## 2. High-level component model

```mermaid
flowchart TD
    UI[Compose UI and ViewModels] --> UC[Use cases]
    UI --> MC[MediaController]
    MC --> MS[PlaybackService and MediaSession]
    MS --> PC[PlaybackCoordinator]
    PC --> ME[PlaybackEngine interface]
    ME --> M3[Media3 engine]
    ME -. optional, after decision .-> BF[Broad-format native engine]
    UC --> LR[LibraryRepository]
    UC --> PR[Playlist and History Repository]
    LR --> SC[Media scanner]
    LR --> DB[Room database]
    SC --> PM[MediaStore / SAF / ContentResolver]
    PR --> DB
    UC --> DS[DataStore settings]
    PC --> DB
```

The diagram represents TARGET behavior. The current source does not follow this ownership model.

## 3. Playback ownership

### 3.1 Authoritative service

`PlaybackService` owns:

- The active player/engine.
- Queue and current media item.
- MediaSession.
- Audio focus and noisy-route behavior.
- Playback notification.
- Position/resume updates.
- Decoder selection and fallback.
- Playback diagnostics.

The application must not create a separate process-wide audio player in the activity and another player in a video screen.

### 3.2 UI control

The activity obtains a `MediaController` connected to `PlaybackService`. Compose observes controller/player events using lifecycle-aware adapters. `PlayerView` may use the MediaController as its `Player`, allowing the service-owned video player to render to the active surface.

The activity owns:

- Navigation.
- Permission launchers.
- UI-only state such as open sheets.
- The video surface while the video screen or PiP is active.

It does not own playback lifetime.

### 3.3 Engine abstraction

If only Media3 is selected, avoid an unnecessary generic abstraction. If a broad-format engine or hybrid fallback is approved in Part 15, introduce a narrow `PlaybackEngine` contract:

```text
load(request)
prepare()
play/pause/stop
seekTo(position)
setSurface(surface)
setSpeed(speed)
selectAudioTrack(trackId)
selectSubtitleTrack(trackId)
observeState()
release()
```

The contract also returns:

- Engine and decoder identity.
- Container and track information.
- Capabilities.
- Typed failures.
- Dropped frames, underruns, and startup timing in diagnostic builds.

To remain compatible with MediaSession, a non-Media3 engine needs a tested adapter implementing the required Media3 `Player` behavior. That adapter is a major engineering task and must not be hidden inside a UI screen.

## 4. Recommended package/module boundaries

### 4.1 Initial refactor

Keep a single Gradle application module while creating clear packages:

```text
com.auraplayer.app
├── app/                  Application, MainActivity, navigation
├── playback/
│   ├── service/          PlaybackService and MediaSession
│   ├── engine/           Media3 engine and optional adapters
│   ├── model/            Queue, track, decoder, and error models
│   └── diagnostics/      Capability and failure reporting
├── library/
│   ├── scanner/          MediaStore and SAF indexing
│   ├── repository/       Library operations
│   └── model/
├── data/
│   ├── database/         Room entities, DAO, migrations
│   └── settings/         DataStore
├── feature/
│   ├── home/
│   ├── library/
│   ├── player/
│   ├── playlists/
│   └── settings/
└── core/
    ├── ui/
    ├── permissions/
    └── util/
```

Remove or quarantine the current `vault` package until Part 8 requirements are implemented.

### 4.2 Later modularization

Split Gradle modules only after boundaries are stable:

- `:app`
- `:core:model`
- `:core:database`
- `:core:designsystem`
- `:library`
- `:playback:api`
- `:playback:media3`
- Optional `:playback:broadformat`
- Feature modules where build time or ownership justifies them

Prematurely creating many empty modules is not a deliverable.

## 5. Data flow

### 5.1 Library scan

1. UI requests access in context.
2. Permission coordinator returns Granted, Partial, Denied, or PermanentlyDenied.
3. Scan use case switches to `Dispatchers.IO`.
4. Scanner enumerates applicable MediaStore volumes and persisted SAF trees.
5. Scanner emits batches and typed per-source errors.
6. Repository performs a Room transaction to upsert current records and mark/remove stale records without deleting user-created metadata.
7. UI observes Room flows and scan status.

### 5.2 Playback

1. UI sends a stable media ID or external URI to MediaController/custom session command.
2. Service resolves that ID through the repository.
3. Coordinator probes the input and creates a playback request.
4. Auto mode chooses the engine/decoder path.
5. Service updates MediaSession metadata and state.
6. UI, notification, Bluetooth, Android Auto-compatible controllers, and PiP observe the same state.
7. History/resume writes are rate-limited and flushed on pause, stop, transition, and service destruction.

### 5.3 Decoder fallback

1. Classify failure as transient or permanent.
2. Retry transient network/renderer failures with a bounded policy.
3. If the active engine reports unsupported decoder/profile and a tested fallback exists, capture position and selected tracks.
4. Recreate playback through the fallback once.
5. Restore state and record the decision in local diagnostics.
6. If fallback fails, show the typed failure. Never loop indefinitely.

## 6. State management

- ViewModels expose immutable `StateFlow` UI state.
- Use `collectAsStateWithLifecycle`, not lifecycle-unaware collection.
- Persist durable state in Room/DataStore, not `remember`.
- Use `rememberSaveable` only for UI state that can be serialized and is safe to restore.
- Route arguments use stable IDs/encoded URIs rather than holding a `MediaItemEntity` only in memory.
- Process death must restore a player screen or navigate to a safe fallback with a message.

## 7. Concurrency

- Database and ContentResolver I/O run on `Dispatchers.IO`.
- Player operations are serialized on the player application looper.
- Scan requests are coalesced; only one full scan runs at a time.
- Queue mutations are serialized through the service.
- Database playlist mutations use transactions.
- Cancellation must close cursors, streams, and network bodies.

## 8. Dependency injection

Hilt may remain. Bind interfaces to:

- Repositories.
- Scanner implementations.
- Settings store.
- Playback engine factory if multiple engines are approved.
- Clock and coroutine dispatchers for testing.

Do not inject an activity-lifetime player into both activity and service.

## 9. Background work

- User-initiated scans should run in a lifecycle-aware application/use-case scope and display progress.
- Small incremental reconciliation may use WorkManager with constraints.
- Playback uses `MediaSessionService`, not WorkManager.
- Downloads, if later implemented, use Android’s current user-initiated transfer/foreground rules and a separate design.
- Boot resumption is not included until a real user-facing requirement and Media3 playback-resumption implementation exist.

## 10. Error model

Use a sealed/domain error model:

```text
PermissionDenied
UriAccessLost
SourceNotFound
UnsupportedScheme
UnsupportedContainer
UnsupportedVideoCodec
UnsupportedAudioCodec
FormatExceedsCapabilities
DecoderInitializationFailed
CorruptMedia
DrmUnsupported
NetworkUnavailable
HttpFailure
Timeout
DatabaseFailure
UnknownFailure
```

Every error has:

- Safe user message.
- Optional remediation.
- Redacted diagnostic details.
- Retryability.
- Original platform/Media3 error code in diagnostic logs.

## 11. Architecture acceptance criteria

- Only the service owns the active playback engine.
- Rotating, backgrounding, entering PiP, and recreating the activity do not create duplicate players.
- A Bluetooth control and the Compose UI always represent the same queue/state.
- A permanent unsupported-codec error attempts at most one approved fallback.
- The app can unit-test library and player coordination without an Android UI.

