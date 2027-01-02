# Deo TV 1.8.20.4 - Aurora Search & UI Completion

- Mobile search chips and history actions using the existing search presenter.
- Dedicated Settings icons, drawer entrance slide and centered-dialog fade.
- No safety policy or TV navigation changes. Android runtime verification pending.

# Deo TV 1.8.20.3 - Aurora Visual Refinement

- Mobile navigation gradient pill, drawer separators, outlined settings cards, resume card surfaces and duration overlay from real metadata.
- Mobile search field styling. Preserve original search history and safety actions.
- Centered dialogs and TV layouts unchanged by design. Runtime validation pending.

# Deo TV 1.8.20.2 - Aurora Centered Dialog

- Center opt-in mobile panels with rounded corners, dim background and close icon.
- Keep outside-dismiss and original nested Back semantics. Protected dialogs and TV unchanged by design.
- Android runtime verification pending.

# Deo TV 1.8.20.1 — Smart Dialog Dismiss

- Mobile ordinary panels: tap outside to return one level or close.
- Confirmation and unclassified dialogs retain original behaviour.
- Android TV unchanged; no updater or safety engine changes.

# Changelog

## 1.8.20 — Aurora Adaptive UX 3.0 Final UI Polish

- Mobile header logo and icon actions, icon navigation, rounded thumbnails, violet progress and compact settings rows.
- Two or more columns for the Shorts feed with portrait thumbnails; preserve player and content policy.
- Suppress duplicate section headings and Settings refresh action.
- 90/90 regression checks reported on 1.8.18 in phase 1.8.19 (no separate APK). New Android build and runtime checks pending.

## 1.8.18 — Adaptive Performance Optimization

- Reuse mobile feed card children across binds and recycling; reset images and metadata when recycled or blocked.
- Avoid restarting unchanged thumbnail requests on repeated binds.
- Index pagination duplicates with a per-update HashSet while retaining safety filtering and order.
- No changes to TV, updater, playback or safety policy. Android runtime and performance measurements pending.

## 1.8.17 — Tablet & Landscape Experience

- Size mobile feed columns and thumbnails using measured available width; 1–4 columns.
- Preserve visible feed anchor when width changes and adapt Continue Watching tile width.
- Keep original navigation, TV, playback, updater and safety paths. Android build/device acceptance pending.

## 1.8.16 — Mobile Settings & Update Center

- Add mobile-only Back navigation to existing settings dialogs; retain transient overlay behavior.
- Separate guarded mobile Updates entry from About using the original update actions and verification.
- Android build and device acceptance pending.

## 1.8.15 — Mobile Search & Keyboard

- Mobile-only native IME search action, touch-to-edit, clear icon, persistent search bar and resize request.
- Preserve original search rows, voice, filters, history and safety-filtered suggestions; discard stale mobile suggestion callbacks.
- Android compilation and device acceptance pending.

## 1.8.14 — Mobile Shorts & Gesture Controls

- Mobile Shorts: swipe down next, swipe up previous, tap play/pause, hold to open original controls.
- Hide remote hints and previous/next buttons on mobile Shorts; keep Back visible during playback.
- Reuse guarded Shorts group navigation; retain TV, Safety Engine, preload and autoplay.
- Retain original video surface and aspect ratio. Android build/device acceptance pending.

## 1.8.13.2 — Mobile Player Minimal Enhancement

- Restore original player surface, subtitles and controls; remove custom bottom panel.
- Mobile-only Back icon and fullscreen orientation action in the original secondary control row.
- Use original double-tap animation with 10-second seek on mobile when controls are hidden; guard blocked, live and Shorts playback.
- TV behavior and playback engine retained. Android compilation and device acceptance pending.

## 1.8.13.1 — Mobile Player Layout Repair

- Align normal portrait video to the top and place touch controls near the measured video bounds.
- Match subtitle bounds to the portrait surface; restore original layout for landscape, legacy controls, Shorts and PiP.
- Use rounded controls, title/author metadata and a single default control panel; More retains original controls.
- TV and playback engine unchanged. Android build and device acceptance pending.

## 1.8.13 — Mobile touch player preview

- Add optional touch playback controls, seek and orientation on mobile/tablet.
- Retain original player settings overlay and TV player.


## 1.8.12.1 — Mobile UI Repair

- Restore non-overlapping system bars on mobile browse.
- Replace default TV button styling with Aurora ripple controls and compact overlay drawer.
- Remove duplicate Settings; retain original guarded settings route.
- Keep shared feed, authentication, safety, signing and TV UI unchanged.

## 1.8.12 — Mobile Home & Adaptive Feed

- Route mobile and tablet launch through the original SplashPresenter into a native BrowseView.
- Use the shared filtered Home feed, Continue Watching, responsive cards, refresh and per-row continuation.
- Preserve TV browse and existing player, signing and updater.

## 1.8.11 — Aurora Adaptive UX 3.0 / Mobile Navigation
- Native-density mobile shell with hamburger menu, bottom navigation, localized page labels and Android Back behavior.
- Preserve selected page and menu state on activity recreation.
- Module pages are placeholders; actual content continues through the existing authenticated splash. TV launcher, signing and updater unchanged.

## 1.8.10 — Aurora Adaptive UX 3.0 / Universal Device Detection & Architecture
- Make Leanback optional and route the standard Android launcher using television mode, Leanback, television feature, touchscreen and smallest screen width.
- Keep original TV Leanback launcher and deep-link activity; phone/tablet entry uses native-density preview and forwards to existing authenticated splash.
- Preserve package identity, signing, updater and safety logic. Dedicated mobile layouts and persistent manual override remain future work. Device acceptance pending.

## 1.8.9 — Aurora UX 2.0 / Final Stable Release candidate
- Freeze the tested 1.8.8 TV behavior; update release version and documentation only.
- Preserve package identity, signing, updater, safety filtering and rolling preload depth.
- Final Android device acceptance pending. Performance comparison optional.
- Adaptive mobile/tablet UI is planned separately beginning with 1.8.10.

## 1.8.8 — Aurora UX 2.0 / Performance & Regression Testing
- Reuse the Home fragment main-thread handler for progress requests; cancel pending UI work on view destruction.
- Release progress indicator callbacks and old view references; ignore delayed error/progress work when no view exists.
- Retain playback, safety, updater, thumbnail disk cache and rolling preload depth. Device performance measurements pending.

## 1.8.7 — Aurora UX 2.0 / Accessibility & Remote Optimization
- Consistent white focus outline for shared Home controls.
- Localized search, voice and account accessibility labels and button semantics.
- Restore focused navigation section after tab rebuild when possible.
- Improve inactive Featured indicator contrast. Android TV and TalkBack testing pending.

## 1.8.6 — Aurora UX 2.0 / Simple Update Center
- Display installed and available versions, live download progress, average speed and estimated time remaining.
- Cancel downloads, retry failures and confirm installation after existing verification.
- Preserve release identity, signing checks, startup checks and Android installer. Device testing pending.

## 1.8.5 — Aurora UX 2.0 / Simple Search
- High-contrast search field and distinct text focus.
- Direct clear-history action in search settings, with existing confirmation.
- Only auto-focus actual video results; show a localized search error.
- Preserve search filters, voice, Safety Engine, Kids Mode and playback. Android TV testing pending.

## 1.8.4 — Aurora UX 2.0 / Simple Settings
- Nine primary Settings tiles; five existing technical categories under Advanced.
- Restore icons alongside all four primary navigation labels, with adaptive sizing and bounded scrolling.
- Keep account shortcut, existing Settings password gate and About update routes.
- No intended changes to Safety Engine, playback, preloading or saved preferences. Android TV testing pending.

## 1.8.3 — Aurora UX 2.0 / Simple Shorts Experience
- Rolling preload of up to three verified upcoming Shorts (DASH audio/video prefixes; single worker, bounded cache, best effort).
- Compact portrait Shorts information panel without duplicate branding.
- Higher contrast and more readable author, time and remote hints.
- Retain existing measured side gutters, remote input, playback and content filtering. Android TV testing pending.

## 1.8.2 — Aurora UX 2.0 / Simple Video Player
- Compact default controls for profiles without saved button preferences.
- Optional compact preset for existing profiles; original button customization remains available.
- Prioritize speed and captions within their existing control rows. No intended playback or safety logic changes. Android TV testing pending.

## 1.8.1 — Aurora UX 2.0 / Simple Home
- Compact Featured panel, simpler localized actions and high-contrast focus.
- Prioritize Continue Watching directly below Featured when available.
- Preserve content filtering, existing actions and other categories. Android TV testing pending.

## 1.8.0 — Aurora UX 2.0 / Simple Navigation
- Text-only main tabs, clearer remote focus, 48dp tab height and shorter Malay Home label.
- Retain bounded scrolling, account shortcut, search, voice search, Settings and existing playback/safety/update behavior.
- Android TV acceptance testing pending.

## 1.7.2 — In-app update verification
- Minimal version increment to validate automatic publishing and in-app installation from 1.7.1.
- Existing package, signing, security checks and application behavior unchanged.

## 1.7.1 — Public repository updater
- Publish and download updates from the main public repository.
- Use workflow GITHUB_TOKEN instead of a personal publishing token.
- Preserve APK identity, signature and checksum verification.

## 1.7 — Independent update system
- Manual and startup update checks use independent Deo releases.
- Verify APK size, SHA-256, package, version and installed signing certificate.
- Publish verified main-branch releases automatically; reject same or lower version codes.
- Android device testing pending.

## 1.6 — Namespace migration candidate
- First-party common and TV namespaces relocated to org.deotv.common and org.deotv.tv in the CI build tree.
- Retained application ID, signing, persisted preference identity and worker compatibility.
- No intended playback or UI behavior changes. Android build and device verification pending.

## 1.5 — Package migration candidate
- Stable application ID changed to org.deotv.stable; version code 2499.
- Search authority and signed APK identity checks aligned.
- Existing signing key retained; fresh app data required.
- Upstream Firebase crash reporting and upstream update checks disabled for Deo stable.
- Device and Android build verification pending.

## 1.4.1 — Stable (2026-12-25)
- Adaptive navigation spacing for Malay and English.
- Final regression: 17/17 checks reported passed on MECOOL KM2.
- Repository migration to Deo-TV; release documentation and workflow naming.
- Application ID org.smarttube.stable, version code 2498 and permanent signing retained.

## 1.4
- Thumbnail disk cache increased to 48 MiB; bounded fallback dimensions.

## 1.3
- Branding cleanup and project-specific About links; upstream credits retained.

## 1.2
- Gradient focus borders and Settings descriptions.

## 1.1
- Aurora layout refinement.

## 1.0
- Deo TV visual identity and permanent release signing.
- Retains the inherited playback, Shorts, history and content-filtering features.
