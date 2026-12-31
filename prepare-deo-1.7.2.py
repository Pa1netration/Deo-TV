#!/usr/bin/env python3
"""Minimal version bump for testing the existing verified updater."""
import argparse
from pathlib import Path
import sys
p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); a=p.parse_args()
root=Path.cwd()
sys.path.insert(0,str(root/'deo-update'))
from version import read_version
if read_version() != (2502,'1.7.1'): raise SystemExit('Expected Deo TV 1.7.1 (2502); no files changed')
for name, required in {
'deo-update/publish.py': ['REPO=\'Pa1netration/Deo-TV\'','ID=\'org.deotv.stable\''],
'.github/workflows/build-deo.yml': ['GH_TOKEN: ${{ github.token }}','contents: write','python3 deo-update/publish.py'],
'deo-update/DeoUpdateClient.template': ['https://github.com/Pa1netration/Deo-TV/releases/','certs(current).equals(certs(next))'],
'common/src/main/java/com/liskovsoft/smartyoutubetv2/common/app/presenters/dialogs/DeoUpdateClient.java': ['https://github.com/Pa1netration/Deo-TV/releases/','certs(current).equals(certs(next))'],
}.items():
    data=Path(name).read_text()
    if not all(x in data for x in required): raise SystemExit(f'Unexpected baseline: {name}; no files changed')
changes={}
def edit(name,pairs):
    f=Path(name); raw=f.read_bytes(); s=raw.decode('utf8'); nl='\r\n' if '\r\n' in s else '\n'; s=s.replace('\r\n','\n')
    for old,new in pairs:
        if s.count(old)!=1: raise SystemExit(f'Unexpected baseline: {name}: {old!r}; no files changed')
        s=s.replace(old,new,1)
    changes[f]=s.replace('\n',nl).encode()
edit('smarttubetv/build.gradle',[('versionCode 2502','versionCode 2503'),('versionName "1.7.1"','versionName "1.7.2"')])
edit('README.md',[('1.7.1 Public Repository Updater','1.7.2 In-App Update Verification'),('Deo_TV_1.7.1_release_universal.apk','Deo_TV_1.7.2_release_universal.apk'),('`1.7.1`; version code: `2502`','`1.7.2`; version code: `2503`')])
edit('CHANGELOG.md',[('# Changelog\n','# Changelog\n\n## 1.7.2 — In-app update verification\n- Minimal version increment to validate automatic publishing and in-app installation from 1.7.1.\n- Existing package, signing, security checks and application behavior unchanged.\n')])
if not a.check:
    for f,data in changes.items(): f.write_bytes(data)
    assert read_version()==(2503,'1.7.2')
print(('Validated' if a.check else 'Updated')+' '+str(len(changes))+' files. Existing updater and signing unchanged.')
