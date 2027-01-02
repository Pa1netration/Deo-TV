Deo TV 1.8.3 — Simple Shorts Experience + Rolling Preload x3
Replaces the previous 1.8.3 ZIP. Target remains 1.8.3 / 2507, build-2507.
Supported local baselines: 1.8.2 / 2506, or 1.8.3 / 2507 with original HUD migration applied (not yet published).
Run from repository root:
  python -B prepare-deo-1.8.3.py --check
  python -B prepare-deo-1.8.3.py
Inspect git diff before commit. Include deo183_hud.py and deo183-warm-block.txt with the migration script.
The existing HUD improvements are retained. The preload controller maintains up to three distinct upcoming eligible Shorts in the current group and rolls the window forward. It verifies metadata through the existing safety path, retains the exact video/format identities for up to 45 seconds, fetches compatible DASH audio/video prefixes serially, and cancels speculative work on pause, buffering, navigation or release. Child mode, PIP and existing safety gates remain in place. No new player/decoder or offline-download feature.
Existing cache budget remains 16 MiB, up to 2 MiB video + 512 KiB audio per compatible candidate, 8-second best-effort read deadline per candidate. No promise of a complete video download or zero loading; SABR/HLS/other incompatible variants, network conditions, track selection, expired formats, group boundaries and cache misses may require the ordinary playback path. A short video may be only partly cached. No extra group page requests are made.
Logs: BuntalShortsCache: Short prefix read: audio=... video=... (bytes read, may include cached data); Short prefix cache selected (hit not guaranteed). Test on TV and compare startup times across at least 4 Shorts. Validate child mode, safety, pause/buffering, regular videos and updater.
Local testing: migration anchors for both baselines (12 checks) and isolated Java queue logic with stubs (9 checks). These are not a complete Android build or real network/cache test. Signing, updater, application ID and workflow are untouched by the combined patch. No secrets included.
