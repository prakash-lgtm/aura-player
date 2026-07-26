# Part 8 — Security and Privacy

## 1. Security position

AuraPlayer handles personal filenames, viewing/listening history, local URIs, playlists, and potentially private media. These are sensitive even when the app has no account or server.

The production goals are:

- Least privilege.
- Local-first processing.
- No hidden network transmission.
- Authentic release signing.
- Safe handling of untrusted media inputs.
- No false security claims.

## 2. Current risk summary

Critical current risks:

- Fake vault with known default PIN and biometric bypass.
- No file encryption despite encrypted-vault copy.
- Broad/unused permissions.
- Backup enabled without security rules.
- Old alpha security dependency and deprecated API direction.
- Playback of complex untrusted media through outdated libraries.
- No release signature or reproducible source-to-APK process.
- Exceptions swallowed in audio effects, reducing diagnostic visibility.

The current vault must be removed or hidden behind a developer-only flag that cannot enter release builds.

## 3. Threat model

### Protected assets

- User media bytes.
- Filenames and metadata.
- Playlists, favorites, history, and resume position.
- Network media URLs and credentials if later introduced.
- Encryption keys and vault metadata if later introduced.
- App signing keys and CI secrets.

### Threat actors/events

- A malicious or malformed media file exploiting a parser/decoder.
- Another app sending an untrusted intent/URI.
- Unauthorized physical access to an unlocked device.
- Device backup/restore exposing or corrupting secrets.
- A repackaged APK.
- Compromised dependency or build environment.
- Logs/crash reports exposing paths, filenames, tokens, or credentials.
- Interrupted move/encryption causing data loss.

### Out of scope claims

Without a separately reviewed design, AuraPlayer does not protect against:

- A rooted/fully compromised device.
- Screen capture by external cameras.
- OS/vendor compromise.
- A user sharing decrypted content.
- Forensic recovery of original shared-storage files that were not securely erasable.

## 4. Baseline controls

- Remove unused permissions and exported surfaces.
- Validate all incoming URI schemes and MIME/probe results.
- Never construct filesystem paths from untrusted display names.
- Apply timeouts and size limits to network and subtitle inputs.
- Keep Media3/native dependencies current through tested upgrades.
- Enable release shrinking where compatible and retain mapping files securely.
- Use Network Security Config when networking is introduced; disallow cleartext by default.
- Redact media names/paths and URL query tokens from logs.
- Use `MediaSession.Callback.onConnect()` to limit untrusted controller commands.
- Add dependency, secret, and static analysis in CI.
- Maintain a vulnerability response process for codec libraries.

## 5. App signing and binary trust

- Generate a dedicated upload key; never use the debug key for distribution.
- Store signing material outside Git and restrict access.
- Use Play App Signing for Play distribution.
- Record SHA-256 signer certificate fingerprints for each environment.
- Verify release APK/AAB contents and signer before distribution.
- Build tagged releases in CI from a clean checkout.
- Produce software bill of materials/dependency inventory.
- Do not ask users to disable Play Protect.

An APK received independently is not trusted merely because similar source exists.

## 6. Future vault: release gate

The vault remains **DEFERRED** until all requirements below are implemented and reviewed.

### 6.1 User experience

- No default PIN.
- Prefer device credential/biometric-backed key authorization.
- Explain exactly what is encrypted and what metadata may remain visible.
- Explain key loss and recovery behavior before import.
- Auto-lock on configurable background timeout.
- Re-authenticate for export/decrypt and destructive actions.
- Apply rate limiting to PIN attempts; a four-digit PIN alone is weak.

### 6.2 Key design

Recommended model:

- Generate a non-exportable Android Keystore key.
- Require suitable user authentication for key use when product requirements permit.
- Use a per-file random data-encryption key, wrapped by a Keystore-protected key, or a reviewed streaming AEAD design.
- Use authenticated encryption, such as AES-GCM in a correctly designed versioned/chunked format.
- Generate unique nonces according to the chosen construction; nonce reuse is prohibited.
- Authenticate file header/version, chunk order, and metadata required for decryption.
- Never store plaintext PIN as the encryption key or comparison value.
- If an app PIN is retained as fallback, derive verifier/key material using a reviewed password KDF with random salt and calibrated work factor, plus attempt throttling.

Cryptographic format design must receive specialist review before storing real user data.

### 6.3 File operation safety

Import must:

1. Open source through ContentResolver/SAF.
2. Write encrypted bytes to a new app-private temporary file.
3. Flush and close.
4. Verify authenticated decryption and expected length/hash as designed.
5. Atomically publish the encrypted file.
6. Insert database metadata transactionally.
7. Only then offer to remove/trash the original using Android’s user-confirmed MediaStore/SAF operation.

On interruption, retain either the original or a verified encrypted copy. Never leave the only copy in an unverified state.

Export reverses the process to a user-selected destination. Plaintext temporary files are prohibited.

### 6.4 Metadata and display

- Store minimum metadata.
- Consider encrypting title/original filename in the vault database.
- Do not load thumbnails through components that cache plaintext outside the vault policy.
- Clear sensitive in-memory UI state on lock.
- Use `FLAG_SECURE` only after a UX decision; it reduces screenshots but is not encryption.

### 6.5 Backup and recovery

- Exclude Keystore-dependent encrypted preferences, vault database secrets, and inappropriate files from Auto Backup.
- Document whether vault files are device-bound.
- If backup/recovery is supported, design explicit user-held recovery material and authenticated export.
- A restore that cannot recover its key must fail safely and explain the condition.

Android warns that `EncryptedSharedPreferences` should not be backed up when its key will not restore. The current `allowBackup=true` configuration has no exclusion rules.

### 6.6 Biometric flow

- Use AndroidX `BiometricPrompt`.
- Check availability and enrolled authenticators.
- Bind successful authentication to Keystore key use through an approved cryptographic flow.
- Handle lockout, enrollment change, cancellation, and device credential fallback.
- A button setting `isUnlocked = true` is prohibited.

## 7. Privacy policy/data safety

The release privacy policy must state:

- What media/files are read.
- What metadata/history is stored locally.
- Whether anything is transmitted.
- Crash/diagnostic collection and redaction.
- Retention and deletion controls.
- Optional network feature behavior.
- Support contact.

Google Play Data Safety answers must match the binary, included SDKs, and runtime behavior—not the intended roadmap.

## 8. Network security for later features

When direct streams/downloads are added:

- HTTPS by default; cleartext disabled unless a deliberate local-network exception is documented.
- Validate redirects and supported schemes.
- Limit response sizes for playlists/subtitles/metadata.
- Protect credentials with Keystore-backed storage and exclude them from logs/backups.
- Avoid embedding tokens in analytics/crash reports.
- Prevent SSRF-like access if URLs can reach privileged local endpoints and the feature communicates with a backend.
- Use certificate validation; do not ship a permissive trust manager.
- Downloads save through scoped storage and validate content, but never execute downloaded media/code.

## 9. Security release criteria

- Fake vault removed.
- No default credentials.
- Exported components reviewed.
- Permission list matches implemented features.
- Release signer verified.
- Dependency/native library vulnerabilities triaged.
- Malformed media/subtitle corpus does not produce a reproducible app-level crash without a filed blocker decision.
- Backup and network-security configurations reviewed.
- Privacy policy/Data Safety verified against the release binary.

## 10. References

- Android encrypted preferences warning/deprecation: https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences
- Android backup security: https://developer.android.com/privacy-and-security/risks/backup-best-practices
- Google Play malware/uncommon-app policy: https://support.google.com/googleplay/android-developer/answer/17190352
- Google Play permissions policy: https://support.google.com/googleplay/android-developer/answer/16558241

