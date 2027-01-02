<div align="center">
  <img src="smarttubetv/src/main/res/drawable-xhdpi/buntal_launch_mark.png" alt="Deo TV" width="320" />
  <h1>Deo TV</h1>
  <p>A cinematic, remote-first video experience for Android TV and TV boxes.</p>
  <p><strong>1.8.18 Aurora Adaptive UX 3.0 — Adaptive Performance Optimization</strong> · Based on SmartTube 33.01 · Open source</p>
  <p><a href="#features">Features</a> · <a href="#build">Build</a> · <a href="#limitations-and-privacy">Limitations</a> · <a href="#credits-and-license">Credits</a></p>
</div>

Deo TV is an independent modification of [SmartTube](https://github.com/yuliskov/SmartTube), designed for a clean, cinematic television interface with built-in content filtering and convenient playback controls. It is not an official YouTube or Google product, and is not an official SmartTube release.

The RC1 feature baseline was reported working on a MECOOL KM2 Android TV box. The Deo TV rebrand is based on that tested project baseline; the 1.1 through 1.4.1 signed updates were reported working without uninstall; the 17 final regression checks passed on MECOOL KM2. Other devices have not been independently verified.

## Release status

Aurora UX 2.0 versions 1.8.0–1.8.8 passed the acceptance checks reported by the project owner on MECOOL KM2. Version 1.8.9 passed all 24 owner-reported final TV acceptance checks. Version 1.8.10 passed 33 owner-reported TV, phone and tablet checks. Version 1.8.11 passed all 42 owner-reported acceptance checks. Version 1.8.12 routes phones and tablets through the shared authenticated startup into a native feed, with Android device acceptance pending. Versions 1.8.13.2, 1.8.14 and 1.8.15 passed 30, 37 and 38 owner-reported checks respectively. Version 1.8.16 passed 39 of 41 checks and was accepted with a navigation exception. Version 1.8.17 passed owner-reported acceptance. Version 1.8.18 reuses mobile feed card views and indexes pagination duplicates; device acceptance pending. Quantitative performance comparison remains optional.

## Design

<p align="center"><img src="Deo_TV_Design_Reference.jpg" alt="Deo TV cinematic home design concept" width="900" /></p>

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

Up/Down switching applies when the full player controls are hidden. Auto-next runs when an eligible Short finishes in foreground playback. Prebuffering is limited to prefixes of up to three eligible upcoming Shorts and is cancelled when appropriate; it does not guarantee gapless playback.

## Build

The manual **Build Deo TV signed release APK** workflow builds the pinned upstream source and runs the existing tests before signing. Configure the repository signing secrets with `bash setup-deo-signing.sh` on a trusted local device first. Run `gh workflow run build-deo.yml --ref main`. Download the `Deo-TV-build-result` artifact from the successful run. It contains `Deo_TV_1.8.14_release_universal.apk`, `SHA256.txt`, `SIGNING.txt` and `build.log`. A failed run does not publish an unsigned APK.

For local Linux builds, use JDK 17, Android SDK and accepted licenses; run `bash build-buntal.sh` to produce an intermediate APK. The signing step requires the same private key and credentials. Keep keys outside the repository.

### Tests

```sh
bash safety-tests/run.sh
bash safety-tests/run-shorts.sh
bash safety-tests/run-rc.sh
```

The RC audio/resume suite (`safety-tests/run-rc.sh`) is also run by the build script after restoring the source tree and required modules. Test results do not replace Android TV integration tests.

### Build identity and updates

- Current Android application ID for the stable flavor: `org.deotv.stable`.
- Current Android version name: `1.8.9`; version code: `2513`.
- The workflow requires a persistent signing key and verifies the certificate fingerprint before publishing a signed release APK. Upgrades require the same application ID and signing key and a compatible version code. Increase versionCode for each future release.
- Version 1.6 relocates first-party Java/Kotlin namespaces in the CI build tree after existing safety tests. The repository keeps original source paths for overlay and test compatibility; legacy preference keys and scheduled-worker classes remain.
- Version 1.5 is a separate Android package; keep 1.4.1 installed until migration is validated. Local data does not transfer automatically. Upstream Firebase crash reporting is not configured for Deo stable.
- Deo TV checks public releases in Pa1netration/Deo-TV. The workflow uses its repository-scoped GITHUB_TOKEN; no personal token is required.
- Keep signing keys and credentials private. Never commit `keystore.properties` or signing keys.

## Limitations and privacy

- Optimized for Android TV/TV boxes; phone layouts and other operating systems are not the target.
- Metadata filtering can miss unsuitable content or incorrectly block appropriate content. It is not a guarantee of safety. There is no visual or audio content classification model.
- Thumbnails are not visually classified. DASH prebuffering is bounded; SABR preloading is limited to metadata and format preparation.
- Audio leveling is adaptive RMS processing, not professional LUFS normalization. Dolby/DTS passthrough and other formats that bypass the PCM processor may not be leveled.
- Continue Watching uses local playback records and respects the implemented history and incognito restrictions. Older records may not have all metadata flags.
- The app connects to YouTube and may use inherited third-party integrations. The upstream [privacy document](PRIVACY.md) applies specifically to the original SmartTube F-Droid flavor; it is **not** a privacy policy for the Deo TV stable/debug build. A full independent privacy/security audit has not been performed.

## Credits and license

Deo TV is derived from [SmartTube by yuliskov and contributors](https://github.com/yuliskov/SmartTube). It also includes the original project dependencies, including ExoPlayer and AndroidX Leanback. Their respective licenses, notices and documentation are retained.

The root project is distributed under the [MIT License](LICENSE). Third-party components remain subject to their own licenses.

The upstream project has previously published a security notice about potentially affected builds and signing keys. Refer to the [upstream README and announcements](https://github.com/yuliskov/SmartTube) for details. This independent fork does not claim to have been audited or certified by the upstream project.

## Support

Report issues in this repository (if Issues are enabled). Include the device model, Android version, build identifier and steps to reproduce. For build errors, attach the relevant portion of `build.log`. For startup issues, the `BuntalStartup` log tag can help. Remove personal information, credentials and account tokens before sharing logs.

## Stable releases

Signed APKs and checksums are available after successful publication at [Deo TV Releases](https://github.com/Pa1netration/Deo-TV/releases). Development repository is public. Android installation requires user approval.

### Deo TV 1.8.12 — Mobile Home & Adaptive Feed
Phone and tablet use the authenticated BrowsePresenter via a native, adaptive RecyclerView. TV uses the existing BrowseActivity. Existing playback and settings screens remain in use.

### Deo TV 1.8.12.1 — Mobile UI Repair

Mobile browse only: system bar fitting, compact Aurora drawer and navigation, no duplicate Settings, touch card styling. Device acceptance pending.
