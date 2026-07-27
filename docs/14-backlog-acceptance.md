# Part 14 — Backlog and Acceptance Criteria

## 1. Priority definitions

- **P0:** Required before any public production release.
- **P1:** Required for the intended high-quality Release 1 or the broad-format milestone.
- **P2:** Valuable after the core is stable.
- **P3:** Research/idea; no commitment.

## 2. Epics

### EPIC-BUILD — Reproducible and trusted build (P0)

Stories:

- **BUILD-001:** Restore complete Gradle wrapper.
- **BUILD-002:** Define supported JDK/SDK/tool versions.
- **BUILD-003:** Add CI lint/test/build.
- **BUILD-004:** Add safe release signing pipeline.
- **BUILD-005:** Add dependency verification, license inventory, and release record.
- **BUILD-006:** Verify release is non-debuggable and signer-controlled.

Acceptance:

- Clean checkout produces a deterministic release candidate using documented commands.
- Signer and artifact hashes are recorded.

### EPIC-SAFE — Remove misleading/unsafe features (P0)

Stories:

- **SAFE-001:** Remove fake Vault from release navigation.
- **SAFE-002:** Remove false biometric/AES/default PIN behavior.
- **SAFE-003:** Remove unsupported format, HDR, resolution, download, and audio-quality claims.
- **SAFE-004:** Remove unused permissions and dependencies.
- **SAFE-005:** Add privacy/security review checklist.

Acceptance:

- Release binary and strings contain no fake security or compatibility promise.

### EPIC-LIB — Reliable media library (P0)

Stories:

- **LIB-001:** Permission state coordinator.
- **LIB-002:** API-safe, IO-thread MediaStore scanning.
- **LIB-003:** Multi-volume support.
- **LIB-004:** SAF file/folder sources.
- **LIB-005:** Scan reconciliation and missing-source handling.
- **LIB-006:** Nullable/accurate metadata.
- **LIB-007:** Visible scan progress/errors.
- **LIB-008:** Large-library performance.

Acceptance:

- Requirements FR-LIB-001 through FR-LIB-008 pass.

### EPIC-DATA — Durable user state (P0)

Stories:

- **DATA-001:** Replace destructive migration with tested migrations.
- **DATA-002:** Separate scanned metadata from user state.
- **DATA-003:** Stable source-aware media IDs.
- **DATA-004:** Playlist transactions/order.
- **DATA-005:** History/resume/completion persistence.
- **DATA-006:** DataStore-backed settings.

Acceptance:

- Upgrade/rescan/detached-volume tests preserve user-created state.

### EPIC-SESSION — Android-native playback service (P0)

Stories:

- **SESSION-001:** Service owns player.
- **SESSION-002:** UI uses MediaController.
- **SESSION-003:** Notification and MediaSession metadata.
- **SESSION-004:** Audio focus/noisy route.
- **SESSION-005:** Bluetooth/lock-screen controls.
- **SESSION-006:** PiP/surface lifecycle.
- **SESSION-007:** Remove duplicate/unused players.

Acceptance:

- One authoritative queue/player remains synchronized across all controllers.

### EPIC-CORE — Core playback behavior (P0)

Stories:

- **CORE-001:** Contextual library queues.
- **CORE-002:** Bounded retry/typed errors.
- **CORE-003:** Incoming intent/open file.
- **CORE-004:** Seek/speed/repeat/shuffle.
- **CORE-005:** Process-death restoration.
- **CORE-006:** Media details/diagnostics.

Acceptance:

- Required core corpus plays or returns correct actionable error without crash/loop.

### EPIC-TRACKS — Audio/subtitle tracks (P1)

Stories:

- **TRACK-001:** Embedded audio selection.
- **TRACK-002:** Embedded subtitle selection.
- **TRACK-003:** External subtitle picker.
- **TRACK-004:** Sidecar discovery where access permits.
- **TRACK-005:** Subtitle style/offset/preferences.

Acceptance:

- Required track/subtitle corpus passes and selection persists as specified.

### EPIC-CODEC — Broad-format program (P1)

Stories:

- **CODEC-001:** Create corpus manifest and runner.
- **CODEC-002:** Active decoder/capability reporting.
- **CODEC-003:** Update Media3 baseline.
- **CODEC-004:** Spike Media3 decoder extensions.
- **CODEC-005:** Spike libVLC/broad engine.
- **CODEC-006:** Licensing/ABI/size/performance comparison.
- **CODEC-007:** Record engine decision.
- **CODEC-008:** Implement approved Auto/Hardware/Software modes.
- **CODEC-009:** Generate public support matrix.

Acceptance:

- Part 6 support tiers and Part 12 corpus results are versioned and reproducible.

### EPIC-UX — Production UX/accessibility (P1)

Stories:

- **UX-001:** Implement Part 10 navigation.
- **UX-002:** Permission-aware onboarding/empty states.
- **UX-003:** Player/track/decoder error UX.
- **UX-004:** TalkBack/content descriptions.
- **UX-005:** Text scaling/contrast/touch targets.
- **UX-006:** Tablet/multi-window/foldable layouts.
- **UX-007:** String resources/localization readiness.

Acceptance:

- Accessibility and form-factor release suites pass.

### EPIC-AUDIO — Optional real audio features (P1/P2)

Stories:

- **AUDIO-001:** Capability-aware equalizer.
- **AUDIO-002:** Sleep timer.
- **AUDIO-003:** Gapless.
- **AUDIO-004:** Crossfade.
- **AUDIO-005:** Normalization.
- **AUDIO-006:** Decide real visualizer versus labeled animation/removal.

Acceptance:

- Each visible control has measured, persistent effect and device fallback.

### EPIC-RELEASE — Store production release (P0)

Stories:

- **REL-001:** Target API and developer verification.
- **REL-002:** Privacy policy/Data Safety.
- **REL-003:** Media permission declaration.
- **REL-004:** Play App Signing/internal testing.
- **REL-005:** Pre-launch report.
- **REL-006:** Staged rollout and incident runbook.

Acceptance:

- Part 13 release checklist and Part 12 gates pass.

### EPIC-VAULT — Real encrypted vault (P2, separately approved)

Stories cannot be estimated until Part 8 security design review is approved.

Acceptance:

- All Part 8 cryptographic, biometric, backup, interruption, and recovery requirements pass independent review.

## 3. Initial implementation queue

Start in this order:

1. BUILD-001, BUILD-002, BUILD-003.
2. SAFE-001 through SAFE-004.
3. DATA-001 and schema export.
4. LIB-001 and scanner API-boundary tests.
5. LIB-002 through LIB-008.
6. SESSION-001 through SESSION-007.
7. CORE-001 through CORE-006.
8. DATA-002 through DATA-006.
9. TRACKS, UX, and CODEC epics according to Phase 3/4 dependencies.
10. RELEASE epic.

Do not begin EPIC-VAULT or networking while P0 core work remains open.

## 4. Story template

```text
ID and title:
Priority:
Requirement IDs:
User outcome:
Current behavior:
Target behavior:
Out of scope:
Security/privacy impact:
Database/migration impact:
Permissions/manifest impact:
Decoder/media corpus cases:
Accessibility impact:
Acceptance criteria:
Automated tests:
Manual/device tests:
Documentation changed:
Rollback plan:
```

## 5. Definition of Ready

A story is ready when:

- User outcome and scope are clear.
- Applicable requirement IDs are linked.
- Dependencies and architectural decision are resolved.
- Acceptance criteria are testable.
- Required media samples/devices are available.
- Security, permission, database, license, and privacy impact is identified.
- UX copy does not claim unproven behavior.

## 6. Definition of Done

A story is done only when:

- Production code is connected end-to-end.
- Error, denial, unavailable, and lifecycle cases are handled.
- Automated tests pass.
- Required physical-device/media tests pass.
- Accessibility semantics are complete.
- No sensitive data is newly logged.
- Database migration is included/tested if schema changed.
- Dependencies/licenses are recorded if changed.
- Documentation is updated.
- Feature is absent/disabled on unsupported devices.
- No placeholder/default callback remains for the advertised behavior.

## 7. Example acceptance criteria

### Unsupported video

```text
Given an MKV file with a video codec unsupported by all packaged decoders
When the user opens it in Auto mode
Then AuraPlayer attempts no more than the approved fallback count
And stops playback
And displays the detected video codec and a safe remediation
And does not loop, crash, or alter the file
And records a redacted diagnostic error.
```

### First-run audio permission

```text
Given a fresh install
When the user chooses Music Library and grants audio access
Then scanning starts only after the grant result
And runs off the main thread
And the library updates without restarting the app.
```

### Android 10 scan

```text
Given a supported API 29 device
When a library scan runs
Then the query excludes API 30-only columns
And available audio/video appears
And optional missing metadata is Unknown rather than fabricated.
```

### Decoder reporting

```text
Given a supported AVC file
When Auto mode selects a platform hardware decoder
Then diagnostics show the actual decoder name
And the UI labels the active mode Hardware
And the same result is included in the corpus report.
```

## 8. Product-level success measures

Before remote analytics, use internal/test measurements:

- Guaranteed corpus success rate.
- Correct typed-error rate for negative corpus.
- Crash/ANR-free test sessions.
- Local playback startup/seek latency.
- Decoder fallback success and cost.
- Large-library scan time/responsiveness.
- Permission flow completion without forced broad access.
- Accessibility pass rate.

User library contents and filenames are not product metrics.

