# Third-Party Dependency Inventory

This is a source-level inventory for AuraPlayer 1.0.0, not a substitute for a
release-generated software bill of materials or legal review.

## Direct runtime dependencies

| Project | Usage | Declared version source |
|---|---|---|
| AndroidX Core, Activity, Lifecycle, DocumentFile | Android application/lifecycle/document APIs | `gradle/libs.versions.toml` |
| Jetpack Compose, Material 3, Navigation | User interface and navigation | Compose BOM/version catalog |
| AndroidX Media3 | Extraction, playback, MediaSession, UI, data sources | Version catalog |
| AndroidX Room | Local structured persistence | Version catalog |
| AndroidX DataStore | Preferences | Version catalog |
| AndroidX Biometric | Biometric/device-credential prompt | Version catalog |
| Hilt/Dagger | Dependency injection | Version catalog |
| Coil | Local artwork/video frame loading | Version catalog |
| Kotlin/coroutines | Language/runtime concurrency | Kotlin/plugin dependency graph |

## Direct test/build dependencies

- JUnit 4
- Kotlin coroutines test
- AndroidX Test JUnit and Espresso
- AndroidX Room testing
- Android Gradle Plugin
- Kotlin Gradle/Compose plugins
- KSP

## Release requirement

Before distribution, generate and archive the complete resolved dependency
graph for the exact release, including transitive artifacts, artifact hashes,
licenses, notices, and any source-offer obligations. Review each upstream
license from the resolved artifact metadata/source. Do not infer final legal
obligations from this summary.

No FFmpeg, libVLC, native codec pack, advertising SDK, analytics SDK, or remote
network client is intentionally included in Release 1.
