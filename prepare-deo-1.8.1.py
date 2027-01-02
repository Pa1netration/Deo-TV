#!/usr/bin/env python3
"""Guarded Aurora Simple Home migration. Run from repository root."""
import argparse
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

NAV = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/browse/BrowseFragment.java')
ROWS = NAV.parent / 'video/MultipleRowsFragment.java'
GRADLE = Path('smarttubetv/build.gradle')
RES = Path('smarttubetv/src/main/res')

def once(s, old, new):
    if s.count(old) != 1:
        raise ValueError('Missing/ambiguous anchor: ' + old[:110])
    return s.replace(old, new, 1)

def home(s):
    for anchor in ('if (group.getId() == VideoGroup.BUNTAL_CONTINUE_WATCHING_ID) return;',
                   'video.isContentBlocked()', 'mBrowsePresenter.onVideoItemClicked(mFeaturedVideo)',
                   'mBrowsePresenter.onVideoItemLongClicked(mFeaturedVideo)', 'dp(72)',
                   'tab.setCompoundDrawables(null, null, null, null);'):
        if anchor not in s: raise ValueError('Home baseline missing: '+anchor)
    # Change visual presentation only; leave featured selection and filtering intact.
    for old,new in [
        ('overlay.setPadding(dp(28), dp(14), dp(28), dp(14));','overlay.setPadding(dp(24), dp(8), dp(24), dp(8));'),
        ('label.setText("★ FEATURED");','label.setText(R.string.deo_home_featured);'),
        ('label.setBackground(pill(0xffb94364, 0, 12));','label.setBackground(pill(0xff253553, 0, 12));'),
        ('titleParams.topMargin = dp(8);','titleParams.topMargin = dp(5);'),
        ('actionsParams.topMargin = dp(12);','actionsParams.topMargin = dp(8);'),
        ('mHeroWatch = remoteButton("▶ Watch Now");','mHeroWatch = remoteButton(getString(R.string.deo_home_watch));'),
        ('mHeroOptions = remoteButton("ⓘ Details");','mHeroOptions = remoteButton(getString(R.string.deo_home_details));'),
        ('watchBg.addState(new int[]{android.R.attr.state_focused}, deoGradient(20, true));','watchBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));'),
        ('detailsBg.addState(new int[]{android.R.attr.state_focused}, deoGradient(20, true));','detailsBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));'),
        ('dot.setContentDescription("Featured video " + (index + 1));','dot.setContentDescription(getString(R.string.deo_home_featured_item, index + 1));'),
        ('Math.max(190, Math.min(340, (int)(getResources().getConfiguration().screenHeightDp * .47f)))','Math.max(190, Math.min(280, (int)(getResources().getConfiguration().screenHeightDp * .39f)))'),
        ('setFeaturedPanel(mBuntalHero, dp(height), dp(28), dp(14));','setFeaturedPanel(mBuntalHero, dp(height), dp(28), dp(10));'),
    ]: s=once(s,old,new)
    return s

def rows(s):
    for a in ('mRowsAdapter.add(0, mFeaturedRow);','private int findPositionById(int id)', 'if (isCinematicHome()) presenterSelector.addClassPresenter(FeaturedRow.class, new FeaturedRowPresenter());'):
        if a not in s: raise ValueError('Rows baseline missing: '+a)
    return once(s, 'if (position >= 0 && mFeaturedRow != null) position++;', '''if (position >= 0 && mFeaturedRow != null) position++;
            // Keep resume content directly below Featured (or first if there is no Featured).
            // Other screens and all row contents retain their original behavior.
            if (isCinematicHome()) {
                int firstContent = mFeaturedRow != null ? 1 : 0;
                if (videoGroupId == VideoGroup.BUNTAL_CONTINUE_WATCHING_ID) {
                    position = firstContent;
                } else if (position >= 0) {
                    int resumePosition = findPositionById(VideoGroup.BUNTAL_CONTINUE_WATCHING_ID);
                    if (resumePosition == firstContent && position <= resumePosition) {
                        position = resumePosition + 1;
                    }
                }
            }''')

def resource(lang):
    labels = ('Featured','Watch','Details','Featured video %1$d') if lang=='values' else ('Pilihan','Tonton','Butiran','Video pilihan %1$d')
    names=('deo_home_featured','deo_home_watch','deo_home_details','deo_home_featured_item')
    result='<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'+''.join(f'    <string name="{n}">{v}</string>\n' for n,v in zip(names,labels))+'</resources>\n'
    ET.fromstring(result)
    return result.encode()

def plan(root):
    sys.path.insert(0,str(root/'deo-update'))
    from version import read_version
    if read_version(root)!=(2504,'1.8.0'): raise ValueError('Expected Deo TV 1.8.0 / 2504')
    for f,tokens in {'.github/workflows/build-deo.yml':['contents: write','python3 deo-update/publish.py'], 'deo-update/publish.py':["REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'"]}.items():
        if not all(t in (root/f).read_text() for t in tokens): raise ValueError('Unexpected updater baseline: '+f)
    changes={}
    def change(path,fn):
        p=root/path; raw=p.read_bytes(); nl='\r\n' if b'\r\n' in raw else '\n'; changes[p]=fn(raw.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    change(NAV,home); change(ROWS,rows)
    change(GRADLE,lambda s:once(once(s,'versionCode 2504','versionCode 2505'),'versionName "1.8.0"','versionName "1.8.1"'))
    def readme(s):
        for a,b in [('1.8.0 Aurora UX 2.0 — Simple Navigation','1.8.1 Aurora UX 2.0 — Simple Home'),('Deo_TV_1.8.0_release_universal.apk','Deo_TV_1.8.1_release_universal.apk'),('`1.8.0`; version code: `2504`','`1.8.1`; version code: `2505`')]: s=once(s,a,b)
        return s
    change(Path('README.md'),readme)
    change(Path('CHANGELOG.md'),lambda s:once(s,'# Changelog\n','# Changelog\n\n## 1.8.1 — Aurora UX 2.0 / Simple Home\n- Compact Featured panel, simpler localized actions and high-contrast focus.\n- Prioritize Continue Watching directly below Featured when available.\n- Preserve content filtering, existing actions and other categories. Android TV testing pending.\n'))
    for lang in ('values','values-ms'):
        p=root/RES/lang/'deo_simple_home.xml'
        if p.exists(): raise ValueError('Resource already exists: '+str(p))
        changes[p]=resource(lang)
    return changes

def main():
    p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); a=p.parse_args()
    try:
        changes=plan(Path.cwd())
        if not a.check:
            for f,b in changes.items(): f.parent.mkdir(parents=True,exist_ok=True); f.write_bytes(b)
        print(('Validated' if a.check else 'Updated')+f' {len(changes)} files; existing signing, updater, playback and safety code unchanged.')
    except (ValueError,OSError,ImportError) as e: raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__': main()
