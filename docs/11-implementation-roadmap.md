# Part 11 — Implementation and Repair Roadmap

> Status update: the repository implementation phases in this roadmap were
> completed on 2026-07-27. Physical-device, media-corpus, independent security,
> owner signing, and Play Console gates cannot be completed from the source
> workspace. Their exact handoff order is in
> [Part 17](17-release-handoff-checklist.md).

## 1. Roadmap rules

- Complete phases in order unless a dependency is explicitly recorded.
- Do not add new visible features while P0 safety/reproducibility work is open.
- Each phase ends with a demonstrable gate, not only merged code.
- “Works on my phone” is not a phase gate.

## 2. Phase 0 — Safety and reproducible baseline (P0)

### Work

- Remove Vault navigation/UI from all release variants.
- Remove false AES, biometric, 4K/8K, Dolby, Hi-Res, lossless, sidecar subtitle, download, and “premium all-in-one” claims unless backed by working behavior.
- Restore complete Gradle wrapper files for Windows and Unix.
- Add missing ProGuard/R8 rules file and decide release shrinking.
- Add README build prerequisites and supported JDK/SDK versions.
- Add keystore files/properties to `.gitignore`; define CI secret handling.
- Add debug, benchmark/profile if needed, and release build-type rules.
- Establish lint, unit test, instrumented test, and dependency report tasks.
- Export Room schemas.
- Capture a clean baseline build and test result.

### Gate

- A clean checkout builds debug and unsigned/release pipeline artifacts using documented commands.
- CI runs lint and at least a smoke unit test.
- Release UI contains no fake vault/security/format claim.
- No signing secret is committed.

## 3. Phase 1 — Platform compatibility, permissions, and library (P0)

### Work

- Decide minimum SDK in Part 15; update compile/target to API 36.
- Remove unused/inappropriate manifest permissions.
- Fix PlaybackService declaration permission.
- Implement permission coordinator and first-run flow.
- Trigger scans only after access is granted.
- Move scans to IO dispatcher.
- API-gate MediaStore columns and remove `_data` dependence.
- Enumerate supported volumes and SAF sources.
- Reconcile stale/missing records.
- Redesign nullable metadata defaults.
- Add Room schema/migrations per Part 9.
- Make scan status and errors visible.

### Gate

- Library scan passes API 29 (if still supported), 30, 32, 33, 34, 35, and 36 test paths applicable to the chosen minimum.
- Deny/grant/partial/revoke flows pass.
- Large synthetic library scan does not block UI.
- Detached removable storage does not erase user state.

## 4. Phase 2 — One playback architecture (P0)

### Work

- Make PlaybackService own the active Media3 player.
- Remove or replace singleton Activity-owned `AudioPlayerController`.
- Remove unused `VideoPlayerController`.
- Connect Compose through MediaController.
- Attach video surface to the service-owned player.
- Implement MediaSession metadata, notification, queue, and commands.
- Implement audio focus, noisy-route, headset/Bluetooth controls.
- Define service lifecycle and player release.
- Implement typed playback errors and bounded retry.

### Gate

- One active player exists across activity recreation.
- Background audio and notification work on release-gate devices.
- Bluetooth and lock-screen controls stay synchronized.
- PiP and returning to the activity preserve state.
- Permanent failures do not loop.

## 5. Phase 3 — Complete core player features (P0/P1)

### Work

- Create queue from current library/playlist context.
- Persist history, play count, completion, and resume.
- Handle `ACTION_VIEW` in create/new-intent paths.
- Add Open File and Add Folder.
- Complete embedded track selection.
- Implement user-selected external subtitles.
- Implement aspect/orientation policy.
- Add media details and diagnostics.
- Persist real settings through DataStore.
- Remove inert controls or implement them.
- Fix database playlist integrity/reorder behavior.

### Gate

- Recently played, most played, continue watching, favorites, and playlists reflect actual actions.
- Process death restores or safely exits player state.
- External subtitle selection works for required formats.
- Incoming media URIs pass supported/unsupported/access-loss tests.

## 6. Phase 4 — Format compatibility program (P1)

### Work

- Upgrade Media3 and Android dependencies through tested incremental changes.
- Build the licensed media corpus from Part 12.
- Add decoder capability and active-decoder diagnostics.
- Establish Media3/platform baseline across devices.
- Measure missing codec/container combinations.
- Spike targeted Media3 decoder extensions.
- Spike libVLC or another approved broad-format engine if VLC-like coverage remains a core requirement.
- Complete license, binary-size, ABI, battery, thermal, seeking, and crash comparison.
- Decide primary/fallback engine in Part 15.
- Implement only the approved decoder architecture.
- Publish support tiers derived from tests.

### Gate

- Decision document approved.
- Guaranteed-tier corpus passes every release-gate device.
- Device-dependent cases produce correct diagnostics.
- Software mode respects performance/thermal limits and never falsely reports hardware mode.
- Marketing support table is generated from versioned results.

## 7. Phase 5 — UX, accessibility, and optional audio features (P1)

### Work

- Complete Part 10 navigation and states.
- Move strings to resources/localize.
- Conduct TalkBack, text scaling, contrast, touch target, and large-screen audit.
- Implement sleep timer.
- Implement device-aware equalizer only where supported.
- Decide and implement real visualization or label/remove animation.
- Implement gapless/crossfade/normalization only after playback architecture benchmarks.
- Improve track/subtitle styles and offset.

### Gate

- Accessibility release tests pass.
- Every visible setting/control changes real behavior.
- No fabricated metadata badge.
- Phone/tablet/multi-window layouts pass.

## 8. Phase 6 — Production release readiness (P0)

### Work

- Configure release signing and Play App Signing.
- Create application ID/name ownership decision.
- Add privacy policy, Data Safety, support, licenses, and permission declarations.
- Enable and validate R8/resource shrinking as approved.
- Add baseline profile/startup optimization if measurements justify it.
- Add redacted crash and playback diagnostics with consent/configuration.
- Run dependency/security/license scans.
- Run Google Play internal test and pre-launch report.
- Conduct staged rollout with rollback/stop criteria.

### Gate

- All Release Gate tests in Part 12 pass.
- Zero unresolved P0 defects.
- Reproducible signer-verified artifact.
- Store listing matches actual features and compatibility.
- Privacy/security review approved.

## 9. Phase 7 — Post-release candidates (P2)

Independently prioritized:

- HTTPS/HLS/DASH network playback.
- Downloads with current Android transfer policy.
- SMB/network shares.
- Casting.
- Android TV/Auto-specific experiences.
- Real secure vault after Part 8 review.
- Lyrics from local files/authorized providers.
- Playlist import/export.
- Optional broad-format native engine improvements.

None may bypass the core release gates.

## 10. Repair mapping from current defects

| Current defect | Phase |
|---|---|
| Missing Gradle wrapper/tests/signing | 0 |
| Fake vault and fake feature labels | 0 |
| Android 10 scanner/API mismatch | 1 |
| Permission race and main-thread scan | 1 |
| Stale DB rows/destructive migration | 1 |
| Incorrect service permission/ownership | 2 |
| Duplicate/unused players | 2 |
| Infinite retry | 2 |
| Broken incoming intents | 3 |
| No resume/history/real queue | 3 |
| False sidecar subtitle claim | 3 |
| No software decoders/format evidence | 4 |
| Inert settings/sleep timer/accessibility | 5 |
| Sideload warning/release reputation | 6 |

## 11. Change-management discipline

Each pull request should include:

- Requirement IDs addressed.
- Tests added/updated.
- Device/media samples used for playback changes.
- Screenshot/video for UI behavior where useful.
- Permission, privacy, database, binary size, and licensing impact.
- Documentation update.
- Rollback note for schema/engine changes.
