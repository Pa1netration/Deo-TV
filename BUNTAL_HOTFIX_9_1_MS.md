# Buntal TV 33.01 — Preview 9.1 cumulative recovery

GitHub build.log: BrowseFragment.java:363, cannot find symbol requestBuntalShortsAutoplay(boolean) in BrowsePresenter. Log also ran only 23 safety checks instead of 57. The repository's exact state is unknown.

This archive consolidates all nine update ZIPs in release order, with the last version of each file retained. It restores the matching BrowsePresenter from Shorts Autoplay & Prebuffer and keeps the Performance Startup BrowseFragment. No new behavioral optimization or filtering rules are introduced. Intended base: original Buntal TV 33.01 Build Kit.

Apply from the existing repository root. Back up any local custom changes first; archive extraction overwrites managed files.

```sh
cd ~/BuntalBuild/SmartTube-master
git status --short
unzip -o ~/storage/downloads/Buntal_TV_33.01_Performance_Hotfix_9.1.zip
git add .
git commit -m "Restore cumulative Buntal TV Preview 9.1"
git push origin main
gh workflow run build-buntal.yml --ref main
```

Before pushing, if desired, check that the method exists with grep. The GitHub build should report 57 safety checks rather than 23. The Shorts test is separate (bash safety-tests/run-shorts.sh). Local Java parser and XML checks are syntax checks only, not a full Android build. Device performance remains unmeasured.
