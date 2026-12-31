#!/usr/bin/env python3
"""Apply narrow updates to the tested 1.6 repository. Fail closed on mismatched anchors."""
from pathlib import Path
import argparse
import xml.etree.ElementTree as ET
p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); args=p.parse_args()
root=Path.cwd(); helper=root/'deo-update'; pending={}
def edit(path,pairs):
    f=root/path; raw=f.read_bytes(); text=raw.decode('utf8'); newline='\r\n' if '\r\n' in text else '\n'; text=text.replace('\r\n','\n')
    for old,new in pairs:
        if text.count(old)!=1: raise SystemExit(f'Unexpected 1.6 baseline in {path}: {old[:130]!r}; no changes written')
        text=text.replace(old,new,1)
    pending[f]=text.replace('\n',newline).encode()
def add(path,text):
    f=root/path
    if f.exists(): raise SystemExit(f'Unexpected existing file: {path}')
    pending[f]=text.encode()
base='common/src/main/java/com/liskovsoft/smartyoutubetv2/common/app/presenters/'
edit('smarttubetv/build.gradle',[('versionCode 2500','versionCode 2501'),('versionName "1.6"','versionName "1.7"')])
edit('migrate-deo-namespace.py',[("    for token in ('applicationId \"org.deotv.stable\"', 'versionCode 2500', 'versionName \"1.6\"'):",'''    codes = re.findall(r'(?m)^\\s*versionCode\\s+(\\d+)\\s*$', gradle)
    names = re.findall(r'(?m)^\\s*versionName\\s+"[0-9]+(?:\\.[0-9]+){1,3}"\\s*$', gradle)
    if len(codes) != 1 or len(names) != 1 or int(codes[0]) < 2501: fail('invalid Deo release version')
    for token in ('applicationId "org.deotv.stable"',):''')])
edit('sign-deo.sh',[("grep -Fq \"package: name='org.deotv.stable' versionCode='2500' versionName='1.6'\" \"$TMP/SIGNING.txt\"",'''version=$(python3 deo-update/version.py)
read -r code name <<< "$version"
grep -Fq "package: name='org.deotv.stable' versionCode='$code' versionName='$name'" "$TMP/SIGNING.txt"
APK="Deo_TV_${name}_release_universal.apk"'''),('buntal-output/Deo_TV_1.6_release_universal.apk','"buntal-output/$APK"'),('sha256sum Deo_TV_1.6_release_universal.apk','sha256sum "$APK"')])
edit(base+'dialogs/AppUpdatePresenter.java', [('''            if (forceCheck) {
                MessageHelpers.showMessage(getContext(), "Deo TV: https://github.com/Pa1netration/Deo-TV/releases");
            }
            onFinish();''','''            checkDeoUpdate(forceCheck);
            onFinish();'''),('    @Override\n    public void onUpdateFound', (helper/'presenter-methods.template').read_text()+'    @Override\n    public void onUpdateFound'),('''                    GeneralData.instance(getContext()).setChangelog(changelog);
                    mUpdateChecker.installUpdate();''','''                    installSelected(changelog, apkPath);'''),('''                GeneralData.instance(getContext()).setChangelog(changelog);
                mUpdateChecker.installUpdate();''','''                installSelected(changelog, apkPath);''')])
add(base+'dialogs/DeoUpdateClient.java',(helper/'DeoUpdateClient.template').read_text())
edit(base+'settings/AboutSettingsPresenter.java',[('        appendUpdateSource(settingsPresenter);','''        if (!"org.deotv.stable".equals(getContext().getPackageName())) {
            appendUpdateSource(settingsPresenter);
        }''')])
edit('smarttubetv/src/main/AndroidManifest.xml',[('    <uses-permission android:name="android.permission.INTERNET" />','''    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />'''),('        <!-- Lazy WorkManager init.', '''        <provider android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.deo-updates"
            android:exported="false" android:grantUriPermissions="true">
            <meta-data android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/deo_update_paths" />
        </provider>

        <!-- Lazy WorkManager init.''')])
add('smarttubetv/src/main/res/xml/deo_update_paths.xml','''<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <cache-path name="deo_updates" path="deo-updates/" />
</paths>
''')
# Use a separate FileProvider subclass so a dependency's provider with the same class will not merge.
f=root/'smarttubetv/src/main/AndroidManifest.xml'
pending[f]=pending[f].replace(b'android:name="androidx.core.content.FileProvider"',b'android:name="com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.DeoUpdateFileProvider"',1)
add(base+'dialogs/DeoUpdateFileProvider.java','''package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs;
public final class DeoUpdateFileProvider extends androidx.core.content.FileProvider {}
''')
edit('.github/workflows/build-deo.yml',[('permissions:\n  contents: read','''permissions:
  contents: read
concurrency:
  group: deo-release-build
  cancel-in-progress: false'''),('          if-no-files-found: error','''          if-no-files-found: error
      - name: Publish verified Deo TV release
        if: success() && github.ref == 'refs/heads/main'
        env:
          GH_TOKEN: ${{ secrets.DEO_RELEASE_TOKEN }}
        run: python3 deo-update/publish.py''')])
edit('README.md',[('1.6 Namespace Migration Candidate','1.7 Independent Update System'),('Deo_TV_1.6_release_universal.apk','Deo_TV_1.7_release_universal.apk'),('`1.6`; version code: `2500`','`1.7`; version code: `2501`'),('A dedicated Deo TV in-app update channel has not been established. Use trusted builds from this repository; do not install upstream SmartTube updates as Deo TV updates.','Deo TV 1.7 checks the independent public distribution repository Pa1netration/Deo-TV-Releases. Publishing requires a scoped DEO_RELEASE_TOKEN secret; never include credentials in the APK.'),('Signed APKs and checksums are available from [GitHub Releases](https://github.com/Pa1netration/Deo-TV/releases). Access requires repository permission. Verify SHA-256 before installation.','Signed APKs and checksums are available after successful publication at [Deo TV Releases](https://github.com/Pa1netration/Deo-TV-Releases/releases). Development repository remains private. Android installation requires user approval.')])
edit('CHANGELOG.md',[('# Changelog\n','# Changelog\n\n## 1.7 — Independent update system\n- Manual and startup update checks use independent Deo releases.\n- Verify APK size, SHA-256, package, version and installed signing certificate.\n- Publish verified main-branch releases automatically; reject same or lower version codes.\n- Android device testing pending.\n')])
for path,data in pending.items():
    if path.suffix=='.xml': ET.fromstring(data)
    if path.suffix=='.py': compile(data,str(path),'exec')
print(f'Baseline validated: {len(pending)} planned files')
if not args.check:
    for path,data in pending.items(): path.parent.mkdir(parents=True,exist_ok=True); path.write_bytes(data)
    print('Deo TV 1.7 prepared. Review git diff before push.')
