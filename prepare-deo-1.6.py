#!/usr/bin/env python3
"""Prepare existing 1.5 checkout, preserving unrelated changes."""
from pathlib import Path
import argparse
import subprocess
import sys

p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); args=p.parse_args()
root=Path.cwd(); pending={}
def edit(path,pairs):
    f=root/path; data=f.read_bytes()
    for before,after in pairs:
        a,b=before.encode(),after.encode()
        if data.count(a)!=1: raise SystemExit(f'Unexpected baseline in {path}: {before!r}; no files written')
        data=data.replace(a,b,1)
    pending[f]=data

edit('smarttubetv/build.gradle',[('versionCode 2499','versionCode 2500'),('versionName "1.5"','versionName "1.6"')])
edit('build-buntal.sh',[('bash gradlew :smarttubetv:assembleStstableRelease --no-daemon --stacktrace','python3 "$ROOT/migrate-deo-namespace.py" --workspace "$WORK/source"\nbash gradlew :smarttubetv:assembleStstableRelease --no-daemon --stacktrace')])
edit('sign-deo.sh',[("package: name='org.deotv.stable' versionCode='2499' versionName='1.5'","package: name='org.deotv.stable' versionCode='2500' versionName='1.6'"),('buntal-output/Deo_TV_1.5_release_universal.apk','buntal-output/Deo_TV_1.6_release_universal.apk'),('sha256sum Deo_TV_1.5_release_universal.apk','sha256sum Deo_TV_1.6_release_universal.apk')])
edit('README.md',[('1.5 Package Migration Candidate','1.6 Namespace Migration Candidate'),('Deo_TV_1.5_release_universal.apk','Deo_TV_1.6_release_universal.apk'),('`1.5`; version code: `2499`','`1.6`; version code: `2500`'),('- Version 1.5 is a separate Android package;', '- Version 1.6 relocates first-party Java/Kotlin namespaces in the CI build tree after existing safety tests. The repository keeps original source paths for overlay and test compatibility; legacy preference keys and scheduled-worker classes remain.\n- Version 1.5 is a separate Android package;')])
edit('CHANGELOG.md',[('# Changelog\n','# Changelog\n\n## 1.6 — Namespace migration candidate\n- First-party common and TV namespaces relocated to org.deotv.common and org.deotv.tv in the CI build tree.\n- Retained application ID, signing, persisted preference identity and worker compatibility.\n- No intended playback or UI behavior changes. Android build and device verification pending.\n')])
if not (root/'migrate-deo-namespace.py').is_file(): raise SystemExit('Missing namespace migration helper')
# Validate the original package ID before modifying any file.
if b'applicationId "org.deotv.stable"' not in pending[root/'smarttubetv/build.gradle']: raise SystemExit('Unexpected application ID')
print(f'Baseline OK: {len(pending)} files to update')
if not args.check:
    for path,data in pending.items(): path.write_bytes(data)
    print('Prepared Deo TV 1.6; inspect git diff before building.')
