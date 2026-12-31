#!/usr/bin/env python3
"""Narrow migration from the 1.7 patch; validates all anchors before writing."""
import argparse
from pathlib import Path
p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); a=p.parse_args()
pending={}
def edit(name,pairs):
    f=Path(name); s=f.read_text()
    for old,new in pairs:
        if s.count(old)!=1: raise SystemExit(f'Unexpected baseline: {name}: {old[:90]!r}; no files changed')
        s=s.replace(old,new,1)
    if f.suffix=='.py': compile(s,name,'exec')
    pending[f]=s
old='Pa1netration/Deo-TV-Releases'; new='Pa1netration/Deo-TV'
edit('smarttubetv/build.gradle',[('versionCode 2501','versionCode 2502'),('versionName "1.7"','versionName "1.7.1"')])
for f in ['deo-update/DeoUpdateClient.template','common/src/main/java/com/liskovsoft/smartyoutubetv2/common/app/presenters/dialogs/DeoUpdateClient.java']:
    edit(f,[(old,new)])
edit('.github/workflows/build-deo.yml', [('permissions:\n  contents: read','permissions:\n  contents: write'),('GH_TOKEN: ${{ secrets.DEO_RELEASE_TOKEN }}','GH_TOKEN: ${{ github.token }}'),("if: success() && github.ref == 'refs/heads/main'","if: success() && github.ref == 'refs/heads/main' && github.repository == 'Pa1netration/Deo-TV'")])
edit('deo-update/publish.py',[(old,new),('Missing DEO_RELEASE_TOKEN secret','Missing workflow GITHUB_TOKEN'),("if not m: raise ValueError('Unexpected release tag in dedicated distribution repository')", "if not m:\n                if r['tag_name'].startswith('build-'): raise ValueError('Invalid Deo build tag')\n                continue  # Legacy manual releases are not updater releases."),("'--repo',REPO,'--title'","'--repo',REPO,'--target',os.environ['GITHUB_SHA'],'--title'"),("if not os.environ.get('GH_TOKEN'):","if os.environ.get('GITHUB_REPOSITORY','').lower()!=REPO.lower(): raise ValueError('Unexpected workflow repository')\n    if not re.fullmatch(r'[0-9a-f]{40}',os.environ.get('GITHUB_SHA','')): raise ValueError('Missing workflow commit SHA')\n    if not os.environ.get('GH_TOKEN'):")])
edit('deo-update/test_publisher.py',[("'GH_TOKEN':'fixture'","'GH_TOKEN':'fixture','GITHUB_REPOSITORY':publish.REPO,'GITHUB_SHA':'a'*40"),("    def test_future_version(self):", "    def test_legacy_release(self):\n        self.assertEqual(publish.release_codes('[{\"tag_name\":\"v1.4.1\",\"draft\":false,\"prerelease\":false},{\"tag_name\":\"build-2501\",\"draft\":false,\"prerelease\":false}]'),[2501])\n    def test_invalid_build_tag(self):\n        self.assertRaises(ValueError,publish.release_codes,'[{\"tag_name\":\"build-invalid\",\"draft\":false,\"prerelease\":false}]')\n    def test_future_version(self):")])
edit('README.md', [('1.7 Independent Update System','1.7.1 Public Repository Updater'),('Deo_TV_1.7_release_universal.apk','Deo_TV_1.7.1_release_universal.apk'),('`1.7`; version code: `2501`','`1.7.1`; version code: `2502`'),('Deo TV 1.7 checks the independent public distribution repository Pa1netration/Deo-TV-Releases. Publishing requires a scoped DEO_RELEASE_TOKEN secret; never include credentials in the APK.','Deo TV checks public releases in Pa1netration/Deo-TV. The workflow uses its repository-scoped GITHUB_TOKEN; no personal token is required.'),('https://github.com/Pa1netration/Deo-TV-Releases/releases','https://github.com/Pa1netration/Deo-TV/releases'),('Development repository remains private.','Development repository is public.')])
edit('CHANGELOG.md',[('# Changelog\n','# Changelog\n\n## 1.7.1 — Public repository updater\n- Publish and download updates from the main public repository.\n- Use workflow GITHUB_TOKEN instead of a personal publishing token.\n- Preserve APK identity, signature and checksum verification.\n')])
pending[Path('setup-deo-distribution.sh')]='#!/usr/bin/env bash\nset -euo pipefail\ngh repo view Pa1netration/Deo-TV --json visibility --jq .visibility | grep -qx PUBLIC\necho "Public Deo-TV repository is ready. No separate distribution repo or token needed."\n'
pending[Path('README-DEO-UPDATER.md')]='''# Deo TV public updater\nUse the main public repository Pa1netration/Deo-TV. The three existing signing secrets remain required. No personal publishing token is needed. Run the main-branch build workflow; install 1.7.1 manually once because 1.7 uses the old endpoint. Increment versionName and versionCode for the next release. Do not manually mark legacy releases as latest. Only verified signed builds are eligible. Test the update to 1.7.2 on Android TV. Keep signing keys private and run trusted main-branch code only.\n'''
print(f'Validated {len(pending)} planned files')
if not a.check:
    for f,s in pending.items(): f.write_text(s)
    print('Migration applied. Review git diff before pushing.')
