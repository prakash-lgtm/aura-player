# Contributing to AuraPlayer

Thank you for your interest in contributing to **AuraPlayer**.

## Before You Start

1. Read the architecture and product scope in [`docs/README.md`](docs/README.md), especially:
   - [`docs/01-product-definition.md`](docs/01-product-definition.md)
   - [`docs/05-target-architecture.md`](docs/05-target-architecture.md)
   - [`docs/08-security-privacy.md`](docs/08-security-privacy.md)
   - [`docs/16-implementation-completion-report.md`](docs/16-implementation-completion-report.md)
2. Maintain strict honesty around media format support and security guarantees—do not add unsupported codec claims or weaken Keystore/backup controls.

## Development Setup

- **JDK:** 17 or 21 (avoid Java 25, which is incompatible with the current Gradle/Kotlin toolchain).
- **Android SDK:** Platform 36 and Build Tools 35+.
- Never commit `.gradle/`, `.idea/`, `local.properties`, keystores, or signing credentials.

## Verification Checklist

Run the local verification suite before opening a pull request:

```bash
./gradlew testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug
```

## Pull Request Guidelines

- Keep changes focused and include unit tests (or Room migration tests when changing database schemas).
- Update relevant documents under `docs/` when modifying architecture, permissions, or storage behavior.
- Never commit release signing keys or `AURA_RELEASE_*` secrets.
