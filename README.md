<div align="center">
  <img src="smarttubetv/src/main/res/drawable-xhdpi/buntal_launch_mark.png" alt="Buntal TV" width="320" />
  <h1>Buntal TV</h1>
  <p>A cinematic, remote-first video experience for Android TV and TV boxes.</p>
  <p><strong>1.0 Stable baseline</strong> · Based on SmartTube 33.01 · Open source</p>
  <p><a href="#features">Features</a> · <a href="#build">Build</a> · <a href="#limitations-and-privacy">Limitations</a> · <a href="#credits-and-license">Credits</a></p>
</div>

Buntal TV is an independent modification of [SmartTube](https://github.com/yuliskov/SmartTube), designed for a clean, cinematic television interface with built-in content filtering and convenient playback controls. It is not an official YouTube or Google product, and is not an official SmartTube release.

The RC1 feature baseline was reported working on a MECOOL KM2 Android TV box. The **1.0 Stable** label refers to that tested project baseline, not a new production-signed APK. Other devices have not been independently verified.

## Design

<p align="center"><img src="Buntal_TV_Design_Reference.png" alt="Buntal TV cinematic home design concept" width="900" /></p>

*Design reference (mockup), not a screenshot of the final app. Actual video rows and artwork depend on the available feed.*

## Features

| Area | Highlights |
| --- | --- |
| Home | Horizontal navigation, featured carousel that scrolls with content, Continue Watching, guest fallback feed |
| Player | Cinematic controls, focus indicators, progress bar and existing playback options |
| Shorts | Vertical playback UI, autoplay on entering Shorts, Up/Down navigation, auto-next and limited prebuffering |
| Audio | Adaptive PCM16 mono/stereo volume leveling and peak limiting |
| Navigation | Redesigned Search, Kids, History and Settings; D-pad and voice search support |
| Safety | Always-on metadata filtering, age restrictions and text filtering for comments and live chat |
| Performance | Lightweight launch screen, deferred startup work, lazy UI initialization and bounded disk caches |

### Remote controls

| Key | Shorts playback |
| --- | --- |
| Up | Previous eligible Short |
| Down | Next eligible Short |
| OK | Player controls |
| Back | Return / dismiss controls |

Up/Down switching applies when the full player controls are hidden. Auto-next runs when an eligible Short finishes in foreground playback. Prebuffering is limited to one next video and is cancelled when appropriate; it does not guarantee gapless playback.

## Build

The repository uses a manual GitHub Actions workflow. The existing build configuration is intentionally retained for reproducibility.

1. Open the repository's **Actions** tab.
2. Select **Build Buntal TV 33.01 debug APK** and run it from the `main` branch.
3. After a successful run, open **Artifacts** and download `Buntal-TV-33.01-build-result`.
4. Extract the archive to obtain `Buntal_TV_33.01_UI_Prototype_debug_universal.apk`, `SHA256.txt` and `build.log`.

From GitHub CLI in the repository:

```sh
gh workflow run build-buntal.yml --ref main
gh run list
```

To build locally on Linux with the Android SDK installed, use JDK 17, Git, an internet connection and accepted Android SDK licenses. Set `ANDROID_HOME` and run:

```sh
bash build-buntal.sh
```

The script restores the pinned upstream commit `03e17e30a205fd6abb7cbfd99131d5191c22b0f8` and its recursive submodules, overlays the Buntal TV source, runs the test suites and assembles the universal `ststableDebug` APK. Results are placed in `buntal-output/`.

### Tests

```sh
bash safety-tests/run.sh
bash safety-tests/run-shorts.sh
```

The RC audio/resume suite (`safety-tests/run-rc.sh`) is also run by the build script after restoring the source tree and required modules. Test results do not replace Android TV integration tests.

### Build identity and updates

- Current Android application ID for the stable flavor: `org.smarttube.stable`.
- Current Android version name: `33.01-buntal-ui.1`; version code: `2491`.
- The workflow creates a **debug APK**, not a production-signed release. An upgrade requires compatible application ID and signing certificate.
- A dedicated Buntal TV update channel and production signing setup have not been established. Use trusted builds from this repository; do not install upstream SmartTube updates as Buntal TV updates.
- Keep signing keys and credentials private. Never commit `keystore.properties` or signing keys.

## Limitations and privacy

- Optimized for Android TV/TV boxes; phone layouts and other operating systems are not the target.
- Metadata filtering can miss unsuitable content or incorrectly block appropriate content. It is not a guarantee of safety. There is no visual or audio content classification model.
- Thumbnails are not visually classified. DASH prebuffering is bounded; SABR preloading is limited to metadata and format preparation.
- Audio leveling is adaptive RMS processing, not professional LUFS normalization. Dolby/DTS passthrough and other formats that bypass the PCM processor may not be leveled.
- Continue Watching uses local playback records and respects the implemented history and incognito restrictions. Older records may not have all metadata flags.
- The app connects to YouTube and may use inherited third-party integrations. The upstream [privacy document](PRIVACY.md) applies specifically to the original SmartTube F-Droid flavor; it is **not** a privacy policy for the Buntal TV stable/debug build. A full independent privacy/security audit has not been performed.

## Credits and license

Buntal TV is derived from [SmartTube by yuliskov and contributors](https://github.com/yuliskov/SmartTube). It also includes the original project dependencies, including ExoPlayer and AndroidX Leanback. Their respective licenses, notices and documentation are retained.

The root project is distributed under the [MIT License](LICENSE). Third-party components remain subject to their own licenses.

The upstream project has previously published a security notice about potentially affected builds and signing keys. Refer to the [upstream README and announcements](https://github.com/yuliskov/SmartTube) for details. This independent fork does not claim to have been audited or certified by the upstream project.

## Support

Report issues in this repository (if Issues are enabled). Include the device model, Android version, build identifier and steps to reproduce. For build errors, attach the relevant portion of `build.log`. For startup issues, the `BuntalStartup` log tag can help. Remove personal information, credentials and account tokens before sharing logs.
