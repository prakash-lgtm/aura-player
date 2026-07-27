# Part 13 — Build, Release, and Operations

> Implementation update: the checked-in wrapper and build pipeline have been
> repaired. Debug APK and unsigned release AAB generation, unit tests,
> instrumented-test compilation, release lint, R8, and resource shrinking now
> pass. Owner signing and physical-device/Play validation remain release gates.
> See [Part 16](16-implementation-completion-report.md).

## 1. Original build status (pre-repair baseline)

The repository cannot currently build through its checked-in wrapper because:

- `gradle/wrapper/gradle-wrapper.jar` is missing.
- Unix `gradlew` is missing.
- `app/proguard-rules.pro` is referenced but missing.
- No release signing configuration exists.

These are Phase 0 blockers.

## 2. Supported development environment

The repaired project must document and pin:

- JDK version: Java 17 for the current toolchain, revisited during upgrades.
- Android Studio stable version used by the team.
- Android SDK platform/build-tools required by compile SDK.
- Gradle wrapper distribution and checksum.
- Kotlin/AGP/KSP/Hilt/Compose/Media3 compatibility.
- Native NDK/CMake versions if decoder extensions or libVLC integration require them.

`local.properties`, SDK paths, keystores, and credentials are machine-specific and must not be committed.

## 3. Required build commands

After Phase 0 repair, a clean checkout must support:

```text
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew connectedDebugAndroidTest
./gradlew bundleRelease
```

Windows equivalents use `gradlew.bat`.

If native engines are added, their deterministic preparation/build command must be included rather than relying on manually copied `.so` files.

## 4. Build variants

Recommended:

| Variant | Purpose | Rules |
|---|---|---|
| `debug` | Local development | Debuggable; test diagnostics; no production credentials. |
| `internal` | QA/device corpus | Release-like optimization; diagnostic export; separately identifiable package if needed. |
| `release` | Store/public | Non-debuggable; production signing pipeline; false/test features excluded. |

The vault cannot be accidentally enabled by a runtime toggle in release. If experimental code remains, use source-set/build-time exclusion and tests confirming absence.

## 5. Dependency management

- Use one version catalog/source of dependency versions.
- Remove duplicate hard-coded versions where practical.
- Pin versions; do not use dynamic `+` ranges.
- Enable dependency verification/locking as supported by the selected Gradle process.
- Review changelogs and migration guides.
- Upgrade Media3 incrementally and rerun the media corpus after every relevant update.
- Track native decoder source, build flags, license, ABI, and hash.
- Generate a dependency/license inventory for releases.

The current Media3 `1.2.1` is far behind the reviewed stable `1.10.1`; upgrading is required but must be tested.

## 6. Release signing

### Keys

- Debug builds use the standard local debug key only.
- Generate a dedicated upload key for Play.
- Enroll in Play App Signing.
- Store upload key and passwords in an approved secret manager/offline backup.
- Restrict and audit access.
- Document rotation/recovery contacts.

### CI

- Inject signing properties through protected CI secrets.
- Never print secrets.
- Never write signing files into uploaded build artifacts/logs.
- Verify output signer certificate and `android:debuggable=false`.

### Verification record

For every release retain:

```text
versionName/versionCode
Git tag and commit
CI run
AAB/APK SHA-256
upload signer certificate SHA-256
Play app signing certificate SHA-256
dependency/SBOM report
mapping/native symbol artifact locations
test report and approvals
```

## 7. Versioning

- `versionCode` monotonically increases for every Play upload.
- `versionName` follows a documented product version scheme.
- Maintain `CHANGELOG.md` once public release work begins.
- Database schema version and media diagnostics schema are tracked independently.
- Decoder engine/corpus result records include engine version.

Do not label the current prototype `1.0.0` as a production milestone.

## 8. Optimization

- Remove `largeHeap`.
- Enable R8 and resource shrinking for release after keep-rule testing.
- Preserve Media3/Hilt/Room/native reflection rules as required.
- Retain mapping and native debug symbols for crash analysis.
- Measure startup and player startup before adding baseline profiles.
- Avoid packaging unused HLS/DASH/WorkManager/OkHttp/security libraries.
- Review APK/AAB size by ABI and asset.

If a native broad-format engine is included, publish expected download/install size and use Play-delivered splits appropriately.

## 9. CI/CD pipeline

### Pull request

- Documentation/link check.
- Formatting/static analysis.
- Unit and migration tests.
- Lint.
- Debug build.
- Secret/dependency scan.

### Main/nightly

- Instrumented API-boundary tests.
- Media corpus subset on device farm.
- Performance/leak regression.
- Release-like internal artifact.

### Release candidate

- Full corpus and physical device matrix.
- Privacy/permission/license review.
- Signed bundle.
- Internal Play track.
- Pre-launch report.
- Closed/open test as chosen.
- Staged production rollout approval.

## 10. Google Play and distribution

### Preferred

Distribute production through Google Play:

- Verified developer account/application registration.
- Play App Signing.
- Internal testing before public tracks.
- Correct target SDK.
- Media permission declaration where required.
- Privacy policy and Data Safety.
- Store device catalog review.

### Direct/sideload distribution

Direct APK distribution still requires:

- Same controlled release signing key.
- HTTPS download from an owned domain.
- Published SHA-256 and signer fingerprint.
- Version/update plan.
- Developer verification/app registration required by current Android rollout rules.
- A support process for Play Protect false positives.

Do not instruct users to disable security checks. New/rare sideloaded apps can receive uncommon/harm warnings; signed, verified, reputable distribution reduces ambiguity but does not replace secure code.

## 11. Pre-release checklist

- [ ] Tag/commit frozen.
- [ ] CI green.
- [ ] Required media/device corpus green.
- [ ] No P0 issue.
- [ ] Target SDK policy met.
- [ ] Permissions match implemented features.
- [ ] Vault/fake features absent.
- [ ] Version code incremented.
- [ ] Migrations tested.
- [ ] Release signer verified.
- [ ] R8 mapping/native symbols retained.
- [ ] Privacy policy/Data Safety/store text reviewed.
- [ ] Support contact monitored.
- [ ] Rollback/rollout stop criteria approved.

## 12. Observability

### Required local diagnostics

The user-accessible diagnostic report should include, with sensitive values redacted:

- App/build/engine version.
- Device manufacturer/model/Android build.
- Active container/tracks.
- Decoder name and mode.
- Typed playback failure/code.
- Recent fallback decisions.
- Media3 module list.

It must not include raw media bytes, full filenames, unrestricted paths, credentials, or signed URLs unless the user explicitly chooses a more detailed export and sees the content.

### Crash reporting

If remote crash reporting is adopted:

- Record the SDK in privacy/Data Safety.
- Redact media metadata and URLs.
- Obtain any required consent.
- Upload mapping/native symbols.
- Allow internal builds to include richer opt-in diagnostics.

### Operational metrics

Useful aggregate metrics, only with compliant privacy design:

- Crash-free sessions.
- ANR rate.
- Playback start success by broad error class.
- Decoder fallback success.
- Startup latency bands.
- Permission grant/selected/denied flow completion.

Do not collect a user’s media library inventory for analytics.

## 13. Rollout and incident response

### Staged rollout

- Begin with internal/closed testing.
- Production rollout uses small initial percentage and monitored expansion.
- Stop for crash/ANR regression, data loss, playback service loop, permission-policy issue, or security report.

### Incident process

1. Triage severity and affected versions/devices/media class.
2. Preserve redacted evidence and reproduction sample/hash.
3. Stop rollout/unpublish if necessary.
4. Patch in a reviewed branch.
5. Run targeted regression plus release gates.
6. Communicate scope/workaround without asking users to weaken device security.
7. Add a permanent corpus/test case.

## 14. References

- Media3 releases: https://developer.android.com/jetpack/androidx/releases/media3
- Google Play target SDK: https://developer.android.com/google/play/requirements/target-sdk
- Google Play app verification: https://support.google.com/googleplay/android-developer/answer/2992033
- Android developer verification: https://support.google.com/android-developer-console/answer/16561738
