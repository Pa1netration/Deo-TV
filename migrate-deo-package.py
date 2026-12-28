#!/usr/bin/env python3
from pathlib import Path
import sys, re
root=Path.cwd(); pending={}
def edit(path, pairs):
    p=root/path
    raw=p.read_bytes(); text=raw.decode('utf-8'); newline='\r\n' if '\r\n' in text else '\n'; text=text.replace('\r\n','\n')
    for old,new in pairs:
        if text.count(old)!=1:
            raise SystemExit(f'Unexpected baseline in {path}: {old!r}; no files written')
        text=text.replace(old,new,1)
    pending[p]=text.replace('\n',newline).encode('utf-8')
old='org.smarttube.stable'; new='org.deotv.stable'
edit('smarttubetv/build.gradle',[(f'applicationId "{old}"',f'applicationId "{new}"'),('versionCode 2498','versionCode 2499'),('versionName "1.4.1"','versionName "1.5"'),('getGradle().getStartParameter().getTaskRequests().toString().contains("Stbeta") ||\n        getGradle().getStartParameter().getTaskRequests().toString().contains("Ststable")','getGradle().getStartParameter().getTaskRequests().toString().contains("Stbeta")'),("    ststableImplementation('com.google.firebase:firebase-crashlytics:' + firebaseCrashlyticsVersion) {\n        transitive = true\n    }",'    // Deo stable: no upstream Firebase crash reporting configuration.')])
edit('leanbackassistant/src/ststable/res/xml/searchable.xml',[(f'android:searchSuggestAuthority="{old}"',f'android:searchSuggestAuthority="{new}"'),(f'content://{old}/video',f'content://{new}/video')])
edit('leanbackassistant/src/ststable/res/values/strings.xml',[(old,new)])
edit('common/src/main/java/com/liskovsoft/smartyoutubetv2/common/utils/Utils.java',[(f'            "{old}",',f'            "{old}",\n            "{new}",')])
# Filename occurs twice; replace each by its unique surrounding context.
edit('sign-deo.sh',[(f"package: name='{old}'",f"package: name='{new}' versionCode='2499' versionName='1.5'"),('buntal-output/Deo_TV_1.4.1_release_universal.apk','buntal-output/Deo_TV_1.5_release_universal.apk'),('sha256sum Deo_TV_1.4.1_release_universal.apk','sha256sum Deo_TV_1.5_release_universal.apk')])
# Guard upstream update prompts for this independent package; leave other flavors untouched.
edit('common/src/main/java/com/liskovsoft/smartyoutubetv2/common/app/presenters/dialogs/AppUpdatePresenter.java', [('    public void start(boolean forceCheck) {\n        mIsForceCheck = forceCheck;', '''    public void start(boolean forceCheck) {
        if ("org.deotv.stable".equals(getContext().getPackageName())) {
            if (forceCheck) {
                MessageHelpers.showMessage(getContext(), "Deo TV: https://github.com/Pa1netration/Deo-TV/releases");
            }
            onFinish();
            return;
        }
        mIsForceCheck = forceCheck;''')])
edit('README.md', [('1.4.1 Stable Release','1.5 Package Migration Candidate'),('Deo_TV_1.4.1_release_universal.apk','Deo_TV_1.5_release_universal.apk'),('`org.smarttube.stable`.','`org.deotv.stable`.'),('`1.4.1`; version code: `2498`','`1.5`; version code: `2499`'),('- A dedicated Deo TV in-app update channel','- Version 1.5 is a separate Android package; keep 1.4.1 installed until migration is validated. Local data does not transfer automatically. Upstream Firebase crash reporting is not configured for Deo stable.\n- A dedicated Deo TV in-app update channel')])
edit('CHANGELOG.md',[('# Changelog\n','# Changelog\n\n## 1.5 — Package migration candidate\n- Stable application ID changed to org.deotv.stable; version code 2499.\n- Search authority and signed APK identity checks aligned.\n- Existing signing key retained; fresh app data required.\n- Upstream Firebase crash reporting and upstream update checks disabled for Deo stable.\n- Device and Android build verification pending.\n')])
# Retain historical release script; provide a candidate-specific copy, never overwrite old release tags.
p=root/'publish-deo.sh'; t=p.read_text();
for a,b in [(old,new),('2498','2499'),('1.4.1','1.5'),('Aurora Stable','Package Migration Candidate'),("--verify-tag --title","--verify-tag --prerelease --title")]:
    if a not in t: raise SystemExit('Unexpected publish script baseline; no files written')
    t=t.replace(a,b)
pending[root/'publish-deo-1.5.sh']=t.encode()
if '--check' in sys.argv:
    print(f'Baseline matches: {len(pending)} planned files; no writes'); sys.exit(0)
for p,data in pending.items(): p.write_bytes(data)
print(f'Updated {len(pending)} files; review git diff before committing.')
