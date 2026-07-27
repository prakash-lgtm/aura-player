# AuraPlayer Development Documentation

Last reviewed: 2026-07-27

This directory is the engineering source of truth for AuraPlayer. It separates:

- **CURRENT** — behavior that exists in the checked-in Android source.
- **TARGET** — behavior required for the production application.
- **DEFERRED** — useful work that is intentionally outside the first production release.
- **REJECTED** — behavior or claims that must not be shipped.

Parts 1-15 record the initial audit and target design. Part 16 is the current
implementation record and takes precedence where the original assessment uses
the word "current." A feature shown in the UI or `web_preview` is not
considered implemented unless it is connected to production code, persists
correctly, handles errors, and has appropriate verification.

## Document index

| Part | Document | Purpose |
|---|---|---|
| 1 | [Product definition](01-product-definition.md) | Defines what AuraPlayer is, its users, scope, product principles, and honest market positioning. |
| 2 | [Current-state assessment](02-current-state.md) | Describes exactly what the current source contains, what works, and what is incomplete or unsafe. |
| 3 | [Web preview](03-web-preview.md) | Explains what `web_preview/index.html` is and why it is not the Android app or a production website. |
| 4 | [Product and engineering requirements](04-requirements.md) | Lists functional and non-functional requirements with stable identifiers. |
| 5 | [Target architecture](05-target-architecture.md) | Defines components, ownership, data flow, lifecycle, and module boundaries. |
| 6 | [Playback, formats, and decoder strategy](06-playback-formats-decoders.md) | Defines containers, codecs, HW/HW+/SW terminology, target engine modes, protocols, subtitles, and support policy. |
| 7 | [Android compatibility and permissions](07-android-compatibility-permissions.md) | Defines OS support, storage access, runtime permissions, services, intents, and device compatibility. |
| 8 | [Security and privacy](08-security-privacy.md) | Defines threat model, safe vault requirements, backups, privacy, network security, and prohibited behavior. |
| 9 | [Data and storage design](09-data-storage.md) | Defines library scanning, Room schema direction, settings, migrations, playlists, and file operations. |
| 10 | [UI/UX specification](10-ui-ux-specification.md) | Defines navigation, screen behavior, permission/error flows, accessibility, and large-screen behavior. |
| 11 | [Implementation and repair roadmap](11-implementation-roadmap.md) | Converts the audit into ordered development phases and release gates. |
| 12 | [Testing and quality strategy](12-testing-quality.md) | Defines automated testing, media corpus, device matrix, performance, security, and release criteria. |
| 13 | [Build, release, and operations](13-build-release-operations.md) | Defines reproducible builds, signing, CI, Play distribution, observability, and incident handling. |
| 14 | [Backlog and acceptance criteria](14-backlog-acceptance.md) | Provides epics, user stories, priorities, and the project-wide Definition of Done. |
| 15 | [Decisions and open questions](15-decisions-open-questions.md) | Records architectural decisions still required before broad-format development begins. |
| 16 | [Implementation completion report](16-implementation-completion-report.md) | Records what is now implemented, what was verified, and what is still an external release gate. |
| 17 | [Release handoff checklist](17-release-handoff-checklist.md) | Gives the owner the exact signing, device, media-corpus, security, policy, and Play release order. |
| 18 | [Privacy policy draft](18-privacy-policy-draft.md) | Provides a release-review draft that must be completed with publisher contact and store disclosures. |

## Recommended reading order

New contributors should first read Parts 1, 5, 6, 12, 16, and 17. Anyone
working on release engineering must also read Parts 7, 8, 13, and 18. Part 2
is the historical baseline explaining why the repair was needed. The simulated
web preview must not be used as an implementation requirement.

## Documentation maintenance rules

1. Update the applicable document in the same change as a product or architecture change.
2. Never mark a TARGET feature as CURRENT until its acceptance criteria pass.
3. Record decoder support using container, video codec, audio codec, profile, resolution, frame rate, bit depth, HDR type, and device—not only a filename extension.
4. Do not publish percentage-based format claims without a versioned test corpus and published calculation.
5. Add irreversible or security-sensitive decisions to Part 15 before implementation.
