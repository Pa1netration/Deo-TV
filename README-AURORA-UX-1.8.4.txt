Deo TV 1.8.4 — Aurora UX 2.0 / Simple Settings + Navigation Icons
Baseline: 1.8.3 (2507) with Rolling Preload x3, or the original 1.8.4 already applied locally. Target stays 1.8.4 (2508).
Run from the root of the repository:
  python -B prepare-deo-1.8.4.py --check
  python -B prepare-deo-1.8.4.py
Retains the original Simple Settings migration (nine main categories and five Advanced routes, password gate and About updates). Restores the existing Home, Shorts, Kids and History icons beside localized labels. Icons use 18dp / 16dp adaptive sizes and 4dp / 3dp gaps. Existing 48dp tab height, focus border, bounded horizontal scroll and full labels remain. Settings, search, voice and account actions are unchanged.
The check validates anchors before writes. Repeated migration is rejected. Review git diff before committing. No intended changes to application ID, signing, updater, playback, preloading, Safety Engine or preferences.
Android compilation and actual TV navigation must be verified. Local tests use archived Java sources and simulated version/workflow/preload/navigation fixtures.

Hotfix: initial padding is no longer a mandatory exact anchor; adaptive padding is scoped to the tab measurement block. Other baseline checks remain active.
