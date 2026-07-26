# Part 15 — Decisions and Open Questions

## 1. Accepted decisions

### ADR-001 — AuraPlayer is an Android app

**Status:** Accepted  
**Decision:** The native Android application is the product. `web_preview/index.html` is a non-functional design prototype, not a second implementation target or production website.

### ADR-002 — No unsupported percentage claim

**Status:** Accepted  
**Decision:** Do not claim “plays anything” or “99% of formats” until Part 12 defines a corpus, weighting, device matrix, and published result.

### ADR-003 — Remove current vault

**Status:** Accepted  
**Decision:** The current default-PIN/biometric-bypass UI is removed from release. A future vault is a separate security project governed by Part 8.

### ADR-004 — No downloaded executable codec plugins

**Status:** Accepted  
**Decision:** Decoder code must be bundled or delivered through an approved application distribution mechanism. The app will not download and execute arbitrary JAR/DEX/native codec packs from websites.

### ADR-005 — Local-first Release 1

**Status:** Accepted  
**Decision:** Reliable authorized local media playback is completed before network playback, downloads, network shares, casting, or vault.

### ADR-006 — One authoritative playback owner

**Status:** Accepted  
**Decision:** Playback is owned by the service/playback layer, not duplicated across Activity singleton and screen-local controllers.

## 2. Decisions required before Phase 1

### DEC-001 — Minimum Android version

**Recommendation:** API 23 if the team can maintain the full test matrix; otherwise API 26.  
**Current:** API 29.  
**Decision inputs:** Target users/devices, native engine ABI/API constraints, storage complexity, device lab budget, security update expectations.

### DEC-002 — Package/application ownership

Decide:

- Final application ID.
- Product/store name.
- Organization or individual owner.
- Play developer account.
- Support/privacy domain and email.
- Upload/signing key custodians.

Do not publish under a package/key controlled only by an unavailable friend.

### DEC-003 — Broad video permission

Choose:

- Full video-library MediaStore access with Play declaration, plus selected-file/folder fallback.
- Or selected file/folder only without broad video permission.

This affects onboarding, Play review, and library UX.

## 3. Decisions required before broad-format implementation

### DEC-004 — Playback engine strategy

Candidates:

- Media3/platform only.
- Media3 plus targeted decoder extensions.
- libVLC primary.
- Media3 plus libVLC fallback.

Required spike output:

- Corpus results.
- Device results.
- Startup/seek/drop performance.
- Battery/thermal.
- APK/AAB size by ABI.
- MediaSession/PiP/track/subtitle integration complexity.
- Crash/error quality.
- Maintenance ownership.
- License obligations.

**Recommendation:** Repair Media3 core first; make final decision using the spike.

### DEC-005 — Decoder mode names

**Recommendation:** Auto, Hardware, Software, Compatibility.  
Avoid “HW+” unless AuraPlayer defines it explicitly in Help and diagnostics.

### DEC-006 — Packaged ABIs

Choose supported native architectures after user/device data:

- `arm64-v8a` expected primary.
- `armeabi-v7a` only if minimum-device support justifies it.
- `x86_64` if Chromebook/emulator/public support is required.

This decision is irrelevant while no native decoder engine is packaged but becomes a release blocker afterward.

### DEC-007 — Audio codec licensing/passthrough

Decide target support for AC-3/E-AC-3, DTS/DTS-HD, TrueHD, and passthrough. Review patent/license, device output, HDMI/USB/Bluetooth behavior, and store distribution.

### DEC-008 — Proprietary “own extension”

The requester must provide:

- Example filename/extensions.
- Legal format specification or authorized SDK.
- Non-sensitive sample files and hashes.
- Whether content is ordinary media with a renamed extension.
- Encryption/DRM details and rights.
- Expected platforms and source applications.

Without this, the requirement remains “probe renamed ordinary containers when safe.” Proprietary decryption is not assumed.

## 4. Decisions before optional features

### DEC-009 — Network playback scope

Choose direct HTTPS, HLS, DASH, RTSP, SMB, or other sources separately. Each has different authentication, security, cache, and lifecycle requirements.

### DEC-010 — Download scope

Clarify whether downloads mean:

- Saving a direct authorized media URL.
- Offline cache for an owned service.
- Copying local media.

YouTube/service scraping and unauthorized DRM/offline extraction are excluded.

### DEC-011 — Secure vault

Before approval:

- Define threat model and recovery expectation.
- Decide whether device credential is sufficient.
- Obtain cryptographic design review.
- Decide device-bound versus exportable recovery.
- Define original-file deletion behavior.

### DEC-012 — Remote diagnostics/analytics

Choose:

- Local diagnostic export only.
- Privacy-redacted crash reporting.
- Aggregate playback compatibility metrics.

Any remote collection requires policy/Data Safety alignment.

### DEC-013 — Form factors

Choose explicit support for:

- Phone/tablet.
- Foldable.
- Chromebook.
- Android TV.
- Android Auto/Automotive.

Do not imply TV/Auto support from MediaSession alone.

## 5. Decision record template

Create future ADR files or append a concise record:

```text
ID/title:
Date:
Status: Proposed | Accepted | Superseded | Rejected
Owners:
Context:
Options considered:
Evidence:
Decision:
Consequences:
Security/privacy/license impact:
Test/rollout plan:
Supersedes/superseded by:
```

## 6. Questions that do not block immediate repair

The team can complete Phases 0–3 while later deciding:

- libVLC versus targeted extensions.
- Network shares.
- Downloads.
- Vault.
- Casting.
- Lyrics provider.
- TV/Auto.

Do not use these open ideas to delay removing false claims, fixing builds, permissions, scanning, database migrations, and player ownership.

