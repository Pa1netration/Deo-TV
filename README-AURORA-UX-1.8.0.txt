Deo TV 1.8.0 — Aurora UX 2.0 / Simple Navigation
Baseline: 1.7.2 (2503). Target: 1.8.0 (2504).
Run prepare-deo-1.8.0.py --check from the existing repository root, then run it without --check. It changes only BrowseFragment.java, smarttubetv/build.gradle, README.md and CHANGELOG.md. No changes to signing, updater, safety logic, or playback.
Main tabs are text-only, with 48dp height, 15sp/14sp adaptive text, stronger remote focus and a shortened Malay Home label. Search, voice, Settings and direct account shortcut remain. Existing horizontal scrolling remains available when text cannot fit.
Tests: Python syntax and migration tests against a synthetic fixture derived from inspected public 1.7.2 code. Android compilation and real TV layout not verified. If --check fails, stop and inspect the source; do not force replacement.
