DEO TV 1.8.12 — AURORA ADAPTIVE UX 3.0 / MOBILE HOME & ADAPTIVE FEED
Source migration patch (combined subphases 1.8.12.1–1.8.12.6)
Baseline: 1.8.11 stable with 1.8.10 namespace hotfix. Version code 2516.

APPLY
  python -B prepare-deo-1.8.12.py --check
  python -B prepare-deo-1.8.12.py
  python -B migrate-deo-namespace.py --workspace . --check
  git diff --check
The migration validates all old and new SHA-256 digests before writing any changed files.
Use the existing build-deo.yml workflow and signing credentials. Do not regenerate the keystore.

IMPLEMENTATION
- The ordinary launcher forwards to the existing SplashActivity. Device classification selects the registered root BrowseView; TV still uses BrowseActivity, phones/tablets use the internal MobileBrowseActivity.
- Mobile uses native density, hamburger/bottom navigation, adaptive 1/2/3-column RecyclerView and a horizontal Continue Watching row. The existing BrowsePresenter supplies real Home rows, thumbnails, history and continuations.
- Refresh and per-row Load more buttons, progress, error action and empty state. Existing automatic small-row continuation remains in use.
- Existing account and settings password dialogs are retained; the mobile screen also checks that startup authorization ran in the current process, checks account lock, restricts child-mode navigation, and rechecks the existing safety and blocked-channel policy when rendering and selecting cards.
- Video taps route through BrowsePresenter and VideoActionPresenter to the existing player. Other supported content actions and settings use the existing screens; dedicated mobile player, Shorts gestures, search and settings UX remain future phases.

LIMITATIONS
Android compilation and on-device behaviour are NOT validated in this environment. This is a release candidate source patch, not a signed APK or a verified production release. Refresh uses a button, not pull-to-refresh. Pagination uses a Load more button when a next-page key is available; no new infinite-scroll trigger. No new performance comparison required. No manual display-mode override. Account/child/settings restrictions, lifecycle restoration, feed network behavior and TV regression require actual device testing before declaring stable.

LOCAL CHECKS PERFORMED
11 changed files: migration check/apply/idempotency, normalized baseline hash verification, rejection without writes on mismatch, staged Git whitespace check. Java syntax parse (5 files, not Android type resolution), XML parse (3 files), namespace migration check. Existing Java tests: safety 57, Shorts 12, audio/resume 25, adaptive classification 12. Existing publisher tests: 13. Total: 119 existing automated tests passed. These do not validate the new Android feed itself.
