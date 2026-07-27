# AuraPlayer

AuraPlayer is an Android audio/video player under production hardening. Its
Media3 core, media library, playlists, settings, and authenticated encrypted
vault are implemented. Public release still requires physical-device/media
corpus testing, owner-controlled signing, independent security review, and
Google Play pre-launch checks.

AuraPlayer does **not** claim VLC-like universal playback or “99% of formats.”
Actual codec support depends on the container, the packaged Media3 engine, and
the decoders available on each Android device.

Development must follow the indexed documentation in [docs/README.md](docs/README.md).

Start with:

1. [Product definition](docs/01-product-definition.md)
2. [Implementation completion report](docs/16-implementation-completion-report.md)
3. [Playback and decoder strategy](docs/06-playback-formats-decoders.md)
4. [Release handoff checklist](docs/17-release-handoff-checklist.md)
5. [Privacy policy draft](docs/18-privacy-policy-draft.md)

The `web_preview` directory is a non-functional UI mockup, not the Android application or a production website. See [its documentation](docs/03-web-preview.md).

## Build

Prerequisites:

- JDK 17 or 21 (Android Studio's bundled JBR is supported).
- Android SDK Platform 36 and Build Tools 35 or newer.

Check `java -version` before building. The current Gradle/Kotlin toolchain does
not start under Java 25; select JDK 17 or Android Studio's JBR 21 through
`JAVA_HOME` if Java 25 is the machine default.

Windows:

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

macOS/Linux:

```bash
./gradlew assembleDebug lintDebug testDebugUnitTest
```

Release artifacts require an owner-controlled signing key supplied outside Git. Never distribute the debug APK as a production build.

For a signed release, provide these environment variables:

- `AURA_RELEASE_STORE_FILE`
- `AURA_RELEASE_STORE_PASSWORD`
- `AURA_RELEASE_KEY_ALIAS`
- `AURA_RELEASE_KEY_PASSWORD`

Then run `bundleRelease`. Without all four variables Gradle deliberately
creates an unsigned release bundle suitable only for build verification.
