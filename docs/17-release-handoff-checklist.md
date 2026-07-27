# Part 17 - Release Handoff Checklist

This checklist is ordered. Do not publicly distribute AuraPlayer by skipping
ahead. Record evidence, reviewer, date, tested build hash, device, OS, and
result for every gate.

## Gate 1 - Product ownership and naming

- [ ] Confirm the publisher legally owns the AuraPlayer name, package ID,
      artwork, store text, and all bundled media/assets.
- [ ] Replace all placeholder contact/support details.
- [ ] Approve a support lifecycle for Android 6 through Android 16.
- [ ] Prohibit "99%," "all formats," "VLC-like compatibility," "HW+," Dolby,
      DTS, 4K/8K, and security claims unless separately evidenced.
- [ ] Decide whether the static `web_preview` should be deleted, updated, or
      explicitly kept internal.

## Gate 2 - Owner-controlled release identity

- [ ] Create the Google Play Console app under the real owner organization.
- [ ] Enroll in Play App Signing.
- [ ] Generate a dedicated upload key; never reuse the debug key.
- [ ] Store the key/password in an approved secret manager and offline recovery
      process with named custodians.
- [ ] Configure protected CI variables:
      `AURA_RELEASE_STORE_FILE`, `AURA_RELEASE_STORE_PASSWORD`,
      `AURA_RELEASE_KEY_ALIAS`, and `AURA_RELEASE_KEY_PASSWORD`.
- [ ] Build from a clean tagged commit in CI.
- [ ] Verify `android:debuggable=false`, release package ID, version code,
      AAB signer, app-signing certificate, upload certificate, AAB SHA-256, and
      R8 mapping retention.
- [ ] Do not share the generated debug APK as the public app.

## Gate 3 - Automated release checks

- [ ] Run `testDebugUnitTest`.
- [ ] Run `compileDebugAndroidTest`.
- [ ] Run `lintRelease`; triage every warning and accept remaining warnings in
      the release record.
- [ ] Run `bundleRelease` with owner signing.
- [ ] Run `assembleDebug` for test-device diagnosis only.
- [ ] Execute `connectedDebugAndroidTest` on at least one API 23 emulator and
      one modern API 36 emulator/device.
- [ ] Execute every Room migration starting from every schema that has been
      distributed to real users.
- [ ] Archive reports, dependency inventory, Room schemas, mapping file, source
      tag, toolchain versions, and hashes.

## Gate 4 - Device and Android matrix

Test at minimum:

- [ ] API 23/24 low-memory phone.
- [ ] API 28/29 device.
- [ ] API 32 device for legacy media permission behavior.
- [ ] API 33 device for separate audio/video media permissions.
- [ ] API 34 device for selected-media/permission changes.
- [ ] API 35 and API 36 devices.
- [ ] Samsung One UI, Xiaomi/HyperOS, Pixel/AOSP, and one additional major OEM.
- [ ] Phone, tablet/large screen, landscape, and foldable if marketed.

On each applicable device verify:

- [ ] Fresh install, upgrade, process death, reboot, low storage, and uninstall.
- [ ] Deny, grant, revoke, partial access, "don't ask again," and settings
      recovery flows.
- [ ] MediaStore internal/shared volumes, SD card, USB/removable storage, file
      deletion, volume removal/reinsert, and 50,000-item stress library.
- [ ] SAF folder grant persistence, deep trees, inaccessible/cloud documents,
      cycles, removal, and provider failure.
- [ ] Notification, lock screen, wired headset, Bluetooth, audio focus,
      incoming call, noisy route, background restriction, and battery saver.
- [ ] PiP entry/exit, rotation, activity recreation, and return from background.
- [ ] TalkBack, font scaling, display scaling, keyboard/D-pad, touch target,
      contrast, captions, RTL, and dark mode.
- [ ] Startup, scan, scroll, playback, memory, CPU, battery, thermal, and ANR
      behavior.

## Gate 5 - Versioned media corpus

Create a licensed, non-secret corpus and record container, codecs, profiles,
levels, bit depth, HDR, resolution, frame rate, channels, sample rate, subtitle
type, file size, expected result, and hash.

Include:

- [ ] Common MP3, AAC/M4A, Opus/Ogg, Vorbis/Ogg, WAV, FLAC, ALAC.
- [ ] MP4/M4V, Matroska/WebM, MPEG-TS, 3GP, and selected legacy containers.
- [ ] AVC, HEVC 8/10-bit, VP8/9, AV1 where supported, MPEG-4 Part 2, and
      deliberately unsupported samples.
- [ ] Mono/stereo/multichannel, high sample rate, variable bitrate, gapless,
      malformed, truncated, zero-length, huge metadata, and unusual cover art.
- [ ] Embedded/external SRT, WebVTT, TTML, SSA/ASS, PGS/VobSub as applicable,
      multiple tracks, language selection, offsets, malformed text, and RTL.
- [ ] Renamed/custom extensions whose content is valid and invalid.

For every test record:

- [ ] Whether extraction opened.
- [ ] Audio and video decoder names reported by AuraPlayer.
- [ ] Hardware/software/unknown classification.
- [ ] First frame/time, seeking, A/V sync, subtitle sync, completion, and error.
- [ ] CPU, dropped frames, thermal behavior, battery, and device/OS/build.

Publish only claims derived from these results. A failure must identify whether
the source, extractor, decoder, renderer, or output path caused it.

## Gate 6 - Vault security review

- [ ] Obtain review from an Android/cryptography engineer independent of the
      implementer.
- [ ] Review the binary format, nonce construction, associated data, key
      wrapping, authentication validity, lifecycle, memory handling, error
      paths, rollback, deletion, and backup rules.
- [ ] Fuzz headers, manifests, offsets, chunk indexes, lengths, and truncated
      data.
- [ ] Test bit flips, chunk swaps, replay, copied database/files, partial
      import, crash/power loss, full disk, permission loss, and malicious
      document providers.
- [ ] Verify no plaintext temp/cache/thumbnail/log/backup artifact is produced.
- [ ] Test biometric enrollment changes, credential removal, screen-lock
      changes, OS update, restore to a new device, key invalidation, and the
      no-recovery explanation.
- [ ] Confirm that import leaving the original file unchanged is clearly shown.
- [ ] Decide and document the secure-deletion limitation on flash storage.
- [ ] Perform static dependency and secret scanning.
- [ ] Run an authorized mobile application security assessment.
- [ ] Do not market the vault as audited, unbreakable, zero-knowledge, or a
      substitute for device encryption.

## Gate 7 - Privacy, policy, and support

- [ ] Complete Part 18 with publisher identity, contact, website, jurisdiction,
      retention/support process, and effective date.
- [ ] Host the final privacy policy at a stable HTTPS URL.
- [ ] Complete Play Data safety declarations from the exact release build.
- [ ] Complete content rating, target audience, ads, permissions, app access,
      and account-deletion declarations as applicable.
- [ ] Prepare support, security-reporting, vulnerability response, incident
      response, takedown, and update policies.
- [ ] Review open-source licenses and publish required notices.
- [ ] Verify screenshots and store text show only shipping functionality.

## Gate 8 - Play testing and staged production

- [ ] Upload the owner-signed AAB to internal testing.
- [ ] Resolve Play Console policy, manifest, signing, compatibility, and
      pre-launch report findings.
- [ ] Run closed testing with real users and collect consented diagnostic
      details without adding undeclared tracking.
- [ ] Confirm install/update from Play on the release device matrix.
- [ ] Start a small staged production rollout with crash/ANR monitoring and a
      named rollback decision-maker.
- [ ] Pause rollout on data loss, vault integrity failure, security issue,
      repeated playback crash, migration failure, or material policy warning.
- [ ] Expand only after the observation period and release approval are signed.

## About Play Protect "harmful app" warnings

Do not tell users to disable Play Protect. First determine the exact warning
text and capture the app hash, signer certificate, distribution URL, and scan
result. Distinguish an **uncommon-app** notice from an actual potentially
harmful application classification. Google states that new or rare apps may be
classified as uncommon when Play Protect lacks enough information to clear
them; that does not itself mean they are harmful. An actual harmful-app warning
must be investigated rather than attributed to rarity.

For diagnosis, verify whether the shared artifact was a debug build, whether
the signer or package identity changed, whether the download source was
owner-controlled, whether the app matches its claims, and whether any
dependency/behavior violates policy. Use one stable owner identity, Play App
Signing/internal testing, truthful store metadata, minimal permissions, and
Google's appeal/review process if a signed release is incorrectly classified.
A clean local build is not proof that Play Protect will approve a binary.

Official references:

- [Google Play malware policy and uncommon-app note](https://support.google.com/googleplay/android-developer/answer/17190352)
- [Android application signing and Play App Signing](https://developer.android.com/studio/publish/app-signing)
- [Play pre-launch report](https://support.google.com/googleplay/android-developer/answer/9842757)

## Release approval record

The approving record must include:

```text
versionName / versionCode:
source commit and tag:
CI run:
AAB SHA-256:
upload certificate SHA-256:
Play app-signing certificate SHA-256:
R8 mapping location:
device/corpus report:
security review:
privacy/policy approval:
Play pre-launch result:
rollout owner and rollback plan:
approvers and date:
```
