# Buntal TV Preview 9.2 — CacheKeyFactory build hotfix

Base: Performance Hotfix 9.1 already applied. GitHub log: `BuntalShortsCache.java:72` and `:106`, CacheKeyFactory is not a functional interface. The bundled ExoPlayer fork defines both `buildCacheKey(DataSpec)` and `maxDownloadParallelSegments()`.

Replace the two lambdas with a shared explicit factory. Keep the exact URL policy and set maximum parallel segments to 1. No other source files changed; startup, safety, UI and prebuffer limits unchanged.

Validation: Java syntax parse; isolated factory type check against the actual bundled interface with a minimal DataSpec substitute (3 checks); safety (57) and Shorts metrics (12) regression checks. Full Android compilation and playback are not verified.

Apply from repository root after 9.1, then commit and push; run the build workflow again.
