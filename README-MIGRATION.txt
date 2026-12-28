Deo TV 1.5 package migration candidate
Run from the root of the tested 1.4.1 repository with Python 3:
  python migrate-deo-package.py --check
  python migrate-deo-package.py
Review git diff before committing. The script refuses unexpected baseline text before writing any changed files. No keystore or secret changes. Do not rerun on an already migrated tree. Do not run finalize-deo.sh (historical 1.4.1 script).
Keep the old application and its backup. The new package is a separate installation. Upstream Firebase crash reporting and upstream update checks are disabled in the new stable build. Use your private GitHub releases for manual updates. After device testing, publish the candidate with bash publish-deo-1.5.sh RUN_ID, which creates a prerelease, not a stable release.
Local checks: source overlay reconstruction, baseline matching, script execution, XML parse and signing/publishing shell syntax. Android build and device tests not run; the original archive lacks submodule contents and older safety-test patches. Retain those files in your actual repository.
