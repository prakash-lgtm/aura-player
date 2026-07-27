# Part 3 — Web Preview

## 1. What it is

`web_preview/index.html` is a standalone HTML/CSS/JavaScript mobile-frame mockup titled “AuraPlayer - Premium Video & Music Player.”

It contains:

- One static HTML file with inline CSS and JavaScript.
- External Google Fonts and Material Icons links.
- Hard-coded sample songs and videos.
- Simulated screen navigation.
- Simulated play/pause icons and seek controls.
- Random animated equalizer bars.
- An AMOLED theme toggle.
- A JavaScript prompt pretending to unlock a vault.

It is useful only as an early visual reference.

## 2. What it is not

It is not:

- The Android application.
- A web media player.
- A production marketing website.
- Connected to Media3, Room, Android storage, or real media.
- Connected to a backend or database.
- A PWA or installable Android package.
- A test harness for Android behavior.
- Proof that 4K, 8K, HDR10+, Dolby Atmos, FLAC, or AES-256 works.

## 3. Simulated behavior

The preview’s arrays at the bottom of the file provide fake media such as “Avatar 3 4K Official Trailer” and “Patagonia Wilderness 8K.” Selecting an entry only swaps visible HTML elements. No audio or video element loads media.

The visualizer assigns random bar heights every 150 milliseconds. It does not process audio.

The vault code checks whether a JavaScript prompt equals `1234`, then displays:

> “All hidden videos and audio files are securely encrypted with AES-256.”

No file, byte array, encryption key, or cryptographic operation exists. This message is **REJECTED** and must be removed even from prototypes because it misrepresents user security.

## 4. Relationship to the Android UI

The preview and Android application share concepts:

- Library
- Audio player
- Video player
- Mini player
- Equalizer
- Settings
- Vault

They are separate implementations and have drifted. The Android source has five bottom navigation destinations and more Compose screens; the preview starts at a combined library. Neither should automatically be treated as the final UX specification. Part 10 is authoritative.

## 5. Recommended disposition

Choose one of the following:

1. **Keep as a labeled prototype:** Rename the folder to `design_prototype`, add a visible “NON-FUNCTIONAL MOCKUP” banner, remove false security/format claims, and use it only for design discussions.
2. **Archive it:** Preserve it in design history and remove it from the application repository.
3. **Replace it with a real marketing site later:** Create a separate project with product information, privacy policy, support, release links, and verified screenshots. It should not simulate unimplemented features.

The Android application does not need a website to function. Google Play release does require public-facing support/privacy information appropriate to collected data and permissions.

## 6. Preview acceptance rules

If the preview is retained:

- Every simulated feature must be labeled as simulated.
- No security, codec, resolution, HDR, or audio-quality claim may appear without test evidence.
- It must not accept or store personal data.
- It must not be packaged into the Android release.
- It must not be treated as an end-to-end test.

