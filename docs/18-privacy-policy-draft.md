# Part 18 - Privacy Policy Draft

Status: **Draft - not approved for publication**
Last updated: 2026-07-27

The publisher must replace every bracketed field, compare this text against the
exact signed release, obtain appropriate legal review, and host the approved
policy at a stable HTTPS address before public distribution.

## AuraPlayer Privacy Policy

AuraPlayer is provided by **[legal publisher name]** ("we"). This policy
explains how the AuraPlayer Android application handles information.

### Local media access

AuraPlayer requests access to audio and/or video that you choose to make
available. Depending on your Android version and choices, this may occur
through media-library permissions, Android's system file picker, a folder you
select, or an "open with" action.

The app reads media content and technical metadata such as title, artist,
album, duration, file type, size, and playback progress to display and play
your local library. Library records, favorites, playlists, settings, playback
queue, and progress are stored locally on your device.

You can decline broad media access and open individual files instead. You can
remove folder access through AuraPlayer and revoke permissions through Android
settings.

### Private vault

If you use the optional private vault, AuraPlayer creates an encrypted copy in
the app's private storage. The original source file is not automatically
deleted or modified. Vault files and protected title metadata use encryption
keys secured by Android Keystore and require a supported device credential or
strong biometric.

Vault content is not designed to be backed up. A device reset, uninstall,
loss, key invalidation, security-setting change, storage corruption, or failure
without an exported original may make vault content permanently unrecoverable.
You are responsible for keeping any originals or exports you need.

Deleting an item removes AuraPlayer's vault copy and record, but flash storage
and operating-system behavior mean the app cannot promise forensic secure
erasure.

### Network use and data sharing

The Release 1 source does not request Android Internet access and does not
include an account, cloud service, advertising SDK, analytics SDK, or
developer-operated collection endpoint. AuraPlayer does not send the local
media library or vault content to the publisher.

Android, Google Play, the device manufacturer, a file/document provider, or
another app you choose may process data under their own policies. For example,
Google Play may collect installation, security, diagnostic, and purchase data
independently of AuraPlayer. A cloud document provider may access a file when
you select it through Android's system picker.

If the release adds network access, crash reporting, analytics, ads, accounts,
cloud media, remote URLs, or other data processing, this policy and the Play
Data safety declaration must be updated before that release.

### Notifications and playback service

AuraPlayer may request notification permission to show playback controls while
media is playing. The foreground media-playback service is used to continue
authorized playback and provide system, lock-screen, headset, and Bluetooth
controls.

### Data retention and deletion

Local library records and preferences remain until you clear app data or
uninstall the app. Removing a media source may make related library records
unavailable without deleting the underlying user file. Vault records remain
until you delete/export them or clear/uninstall the app, subject to the
unrecoverability and storage limitations above.

To erase AuraPlayer's locally stored application data, use the application's
delete controls where available, Android's **Clear storage** control, or
uninstall the app. Clearing storage or uninstalling destroys access to vault
keys and can permanently make vault content unusable.

### Children

AuraPlayer is **[state intended audience and minimum age]**. The current app
does not knowingly send personal information to the publisher. The publisher
must ensure its store target-audience and content declarations match the final
product and applicable law.

### Security

We use Android application sandboxing and Android Keystore-backed authenticated
encryption for vault content. No system can guarantee absolute security. Keep
Android updated, use a strong screen lock, obtain the app from the publisher's
official distribution channel, and retain backups of content you cannot lose.

### Changes

We may update this policy when the application's behavior or legal obligations
change. We will publish the revised policy with a new effective date and use
any additional notice required by law or the distribution platform.

### Contact

- Publisher: **[legal publisher name]**
- Address: **[postal address if required]**
- Privacy email: **[privacy contact email]**
- Support: **[support URL/email]**
- Security reports: **[security contact/process]**
- Effective date: **[date]**

## Release reviewer checklist

- [ ] No bracketed placeholder remains.
- [ ] The policy matches the release manifest, dependency inventory, network
      behavior, SDKs, storage behavior, and Play Data safety form.
- [ ] Publisher and legal reviewer approved the applicable jurisdictions.
- [ ] The HTTPS policy URL is public, stable, readable without an account, and
      linked in the app/store listing as required.
- [ ] A versioned copy of the approved policy is retained with the release.
