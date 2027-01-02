#!/usr/bin/env python3
"""Guarded Aurora UX 2.0 Shorts HUD migration from 1.8.2."""
import argparse
from pathlib import Path
import sys

TV = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/playback')
HUD = TV / 'other/BuntalShortsHud.java'
PLAYER = TV / 'PlaybackFragment.java'
GRADLE = Path('smarttubetv/build.gradle')

def require(s, *anchors):
    for a in anchors:
        if a not in s:
            raise ValueError('Missing anchor: '+a[:120])

def once(s, old, new):
    if s.count(old) != 1:
        raise ValueError('Missing or ambiguous anchor: '+old[:120])
    return s.replace(old, new, 1)

# Only HUD presentation properties. Keep measured gutters, event routing,
# all localized hints, progress calculations and safety/child-mode checks.
EDITS = (
    ('        TextView brand = text(13, 0xFF8BA9FF, true);\n        brand.setText(R.string.buntal_shorts_brand);\n        add(mInfo, brand, 0);\n', ''),
    ('mTitle.setMaxLines(3);', 'mTitle.setMaxLines(2);'),
    ('add(mInfo, mTitle, 10);', 'add(mInfo, mTitle, 0);'),
    ('mAuthor = text(14, 0xFFCCCCCC, false);', 'mAuthor = text(15, 0xFFE0E0E0, false);'),
    ('add(mInfo, mAuthor, 6);', 'add(mInfo, mAuthor, 4);'),
    ('LayoutParams.MATCH_PARENT, dp(5));', 'LayoutParams.MATCH_PARENT, dp(6));'),
    ('progressParams.topMargin = dp(18);', 'progressParams.topMargin = dp(12);'),
    ('mTime = text(13, 0xFFBBBBBB, false);', 'mTime = text(15, 0xFFE0E0E0, false);'),
    ('add(mInfo, mTime, 6);', 'add(mInfo, mTime, 4);'),
    ('TextView heading = text(15, Color.WHITE, true);', 'TextView heading = text(16, Color.WHITE, true);'),
    ('layout.setPadding(dp(14), dp(15), dp(14), dp(15));', 'layout.setPadding(dp(12), dp(12), dp(12), dp(12));'),
    ('shape(0xDD171E2B, 0xFF39445A, 12)', 'shape(0xE6171E2B, 0xFF39445A, 12)'),
    ('TextView badge = text(15, Color.WHITE, true);', 'TextView badge = text(16, Color.WHITE, true);'),
    ('new LinearLayout.LayoutParams(dp(38), dp(36))', 'new LinearLayout.LayoutParams(dp(36), dp(32))'),
    ('TextView caption = text(14, 0xFFE6E6E6, false);', 'TextView caption = text(15, 0xFFF2F2F2, false);'),
    ('p.leftMargin = dp(9);', 'p.leftMargin = dp(8);'),
    ('add(parent, row, 10);', 'add(parent, row, 6);'),
)

def hud(s):
    require(s, 'setFocusable(false);', 'setClickable(false);',
            'setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);',
            'BuntalShortsMetrics.gutters(', 'if (widths == null) return false;',
            'mSkipHints.setVisibility(canNavigate ? VISIBLE : GONE);',
            'BuntalShortsMetrics.progress(position, duration)',
            'R.string.buntal_shorts_previous', 'R.string.buntal_shorts_next',
            'R.string.buntal_shorts_controls', 'R.string.buntal_shorts_back',
            'mAuthor.setVisibility(TextUtils.isEmpty(author) ? GONE : VISIBLE);')
    for old,new in EDITS:
        s=once(s,old,new)
    return s

def plan(root):
    sys.path.insert(0,str(root/'deo-update'))
    from version import read_version
    if read_version(root)!=(2506,'1.8.2'):
        raise ValueError('Expected Deo TV 1.8.2 / 2506')
    require((root/PLAYER).read_text(), 'new BuntalShortsHud(',
            '!isBuntalShorts(video)', '!video.isContentBlocked() && hud.updateGutters(root, surface)',
            '!GeneralData.instance(root.getContext()).isChildModeEnabled()',
            'hud.bind(video.getTitleFull(), video.getAuthor(), getPositionMs(), getDurationMs(), canNavigate);')
    for f,tokens in {'.github/workflows/build-deo.yml':['contents: write','python3 deo-update/publish.py'],
                     'deo-update/publish.py':["REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'"]}.items():
        require((root/f).read_text(),*tokens)
    changes={}
    def change(path, fn):
        p=root/path; raw=p.read_bytes(); nl='\r\n' if b'\r\n' in raw else '\n'
        changes[p]=fn(raw.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    change(HUD,hud)
    change(GRADLE,lambda s:once(once(s,'versionCode 2506','versionCode 2507'),'versionName "1.8.2"','versionName "1.8.3"'))
    def readme(s):
        for a,b in [('1.8.2 Aurora UX 2.0 — Simple Video Player','1.8.3 Aurora UX 2.0 — Simple Shorts Experience'),
                    ('Deo_TV_1.8.2_release_universal.apk','Deo_TV_1.8.3_release_universal.apk'),
                    ('`1.8.2`; version code: `2506`','`1.8.3`; version code: `2507`')]:
            s=once(s,a,b)
        return s
    change(Path('README.md'),readme)
    change(Path('CHANGELOG.md'),lambda s:once(s,'# Changelog\n','# Changelog\n\n## 1.8.3 — Aurora UX 2.0 / Simple Shorts Experience\n- Compact portrait Shorts information panel without duplicate branding.\n- Higher contrast and more readable author, time and remote hints.\n- Retain existing measured side gutters, remote input, playback and content filtering. Android TV testing pending.\n'))
    return changes

def main():
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true'); a=p.parse_args()
    try:
        changes=plan(Path.cwd())
        if not a.check:
            for f,b in changes.items(): f.write_bytes(b)
        print(('Validated' if a.check else 'Updated')+f' {len(changes)} files. Playback, safety checks, signing and updater are unchanged.')
    except (ValueError,OSError,ImportError) as e:
        raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__':main()
