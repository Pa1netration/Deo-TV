#!/usr/bin/env python3
"""Guarded Simple Navigation migration, for Deo TV 1.7.2 only."""
import argparse
import re
import sys
from pathlib import Path

NAV = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/browse/BrowseFragment.java')
GRADLE = Path('smarttubetv/build.gradle')

def replace_once(text, old, new):
    if text.count(old) != 1:
        raise ValueError('Missing or ambiguous baseline anchor: ' + old[:120])
    return text.replace(old, new, 1)

def transform_nav(s):
    for anchor in ('mBrowsePresenter.requestBuntalShortsAutoplay(id == MediaGroup.TYPE_SHORTS);',
                   'selectSection(indexOf(id), false);',
                   'navParams.setMargins(dp(12), 0, dp(12), 0);',
                   'scroll.setFillViewport(false);',
                   'mDeoNavSlot.setClipChildren(true);',
                   'SearchPresenter.instance(requireContext()).startSearch(null)',
                   'SearchPresenter.instance(requireContext()).startVoice()',
                   'AccountSelectionPresenter.instance(requireContext()).nextAccountOrDialog()'):
        if anchor not in s: raise ValueError('Missing navigation baseline: '+anchor)
    s=replace_once(s,'screen.addView(createBuntalHeader(), new LinearLayout.LayoutParams(-1, dp(68)));',
                     'screen.addView(createBuntalHeader(), new LinearLayout.LayoutParams(-1, dp(72)));')
    start=s.index('    private void rebuildBuntalTabs() {')
    end=s.index('    private void updateBuntalSelection(int id) {',start)
    nav=s[start:end]
    nav=replace_once(nav,'TextView tab = settings ? iconButton(res, section.getTitle()) : remoteButton(section.getTitle());',
'''String label = section.getTitle();
            // Keep the full localized title for accessibility; shorten only the Malay Home label.
            if (id == MediaGroup.TYPE_HOME && "Laman Utama".equalsIgnoreCase(label)) label = "Utama";
            TextView tab = settings ? iconButton(res, section.getTitle()) : remoteButton(label);''')
    # Replace only the main-tab decoration block, not any shared button or player behavior.
    pattern=r'(?s)if \(!settings\) \{\s*tab\.setTextSize\(14\);\s*tab\.setPadding\(dp\(6\), 0, dp\(6\), 0\);\s*Drawable icon = ContextCompat\.getDrawable\(requireContext\(\), res\);\s*if \(icon != null\) \{.*?tab\.setCompoundDrawablePadding\(dp\(4\)\);\s*\}\s*\}'
    decoration='''if (!settings) {
                tab.setTextSize(15);
                tab.setPadding(dp(12), 0, dp(12), 0);
                tab.setMinWidth(dp(64));
                tab.setCompoundDrawables(null, null, null, null);
                tab.setEllipsize(null);
                StateListDrawable navBg = new StateListDrawable();
                navBg.addState(new int[]{android.R.attr.state_focused}, pill(0xff374b79, Color.WHITE, 20));
                navBg.addState(new int[]{android.R.attr.state_selected}, deoGradient(20, false));
                navBg.addState(new int[]{}, pill(Color.TRANSPARENT, 0, 20));
                tab.setBackground(navBg);
            }'''
    nav,n=re.subn(pattern,lambda _:decoration,nav)
    if n!=1: raise ValueError('Unexpected main tab decoration; no files changed')
    nav=replace_once(nav,'new LinearLayout.LayoutParams(settings ? dp(compact ? 40 : 48) : -2, dp(44))','new LinearLayout.LayoutParams(settings ? dp(compact ? 40 : 48) : -2, dp(48))')
    nav=replace_once(nav,'tab.setTextSize(tier == 0 ? 14 : 13);','tab.setTextSize(tier == 0 ? 15 : 14);')
    nav=replace_once(nav,'int pad = dp(tier == 0 ? 6 : 4);','int pad = dp(tier == 0 ? 12 : 6);')
    nav=replace_once(nav,'tab.setCompoundDrawablePadding(dp(tier == 0 ? 4 : 3));','tab.setCompoundDrawablePadding(0);')
    nav=replace_once(nav,'View.MeasureSpec.makeMeasureSpec(dp(44), View.MeasureSpec.EXACTLY));','View.MeasureSpec.makeMeasureSpec(dp(48), View.MeasureSpec.EXACTLY));')
    return s[:start]+nav+s[end:]

def plan(root):
    sys.path.insert(0,str(root/'deo-update'))
    from version import read_version
    if read_version(root)!=(2503,'1.7.2'): raise ValueError('Expected Deo TV 1.7.2 / 2503')
    for f,tokens in {'.github/workflows/build-deo.yml':['contents: write','python3 deo-update/publish.py'], 'deo-update/publish.py':["REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'"]}.items():
        if not all(t in (root/f).read_text() for t in tokens): raise ValueError('Unexpected updater baseline: '+f)
    changes={}
    def change(p,fn):
        f=root/p; raw=f.read_bytes(); nl='\r\n' if b'\r\n' in raw else '\n'; s=raw.decode('utf-8').replace('\r\n','\n'); changes[f]=fn(s).replace('\n',nl).encode('utf-8')
    change(NAV,transform_nav)
    change(GRADLE,lambda s:replace_once(replace_once(s,'versionCode 2503','versionCode 2504'),'versionName "1.7.2"','versionName "1.8.0"'))
    def readme(s):
        for a,b in [('1.7.2 In-App Update Verification','1.8.0 Aurora UX 2.0 — Simple Navigation'),('Deo_TV_1.7.2_release_universal.apk','Deo_TV_1.8.0_release_universal.apk'),('`1.7.2`; version code: `2503`','`1.8.0`; version code: `2504`')]: s=replace_once(s,a,b)
        return s
    change(Path('README.md'),readme)
    change(Path('CHANGELOG.md'),lambda s:replace_once(s,'# Changelog\n','# Changelog\n\n## 1.8.0 — Aurora UX 2.0 / Simple Navigation\n- Text-only main tabs, clearer remote focus, 48dp tab height and shorter Malay Home label.\n- Retain bounded scrolling, account shortcut, search, voice search, Settings and existing playback/safety/update behavior.\n- Android TV acceptance testing pending.\n'))
    return changes

def main():
    p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); args=p.parse_args()
    try:
        changes=plan(Path.cwd())
        if not args.check:
            for f,b in changes.items(): f.write_bytes(b)
        print(('Validated' if args.check else 'Updated')+' '+str(len(changes))+' files; application ID, signing, updater and safety code unchanged.')
    except (ValueError,OSError,ImportError) as e:
        raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__': main()
