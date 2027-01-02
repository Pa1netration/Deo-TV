#!/usr/bin/env python3
"""Guarded Simple Video Player migration. Run from repository root."""
import argparse
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

TV = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv')
COMMON = Path('common/src/main/java/com/liskovsoft/smartyoutubetv2/common')
GLUE = TV / 'ui/playback/other/VideoPlayerGlue.java'
PREFS = COMMON / 'prefs/PlayerTweaksData.java'
SETTINGS = COMMON / 'app/presenters/settings/PlayerSettingsPresenter.java'
GRADLE = Path('smarttubetv/build.gradle')
RES = Path('common/src/main/res')

ESSENTIAL = ('PLAY_PAUSE', 'PREVIOUS', 'NEXT', 'VIDEO_SPEED', 'HIGH_QUALITY', 'SUBTITLES')
# Only presentation flags: no CONTENT_BLOCK or unknown bits are cleared.
OPTIONAL = ('SEARCH','PIP','SCREEN_DIMMING','VIDEO_STATS','OPEN_CHANNEL','SUBSCRIBE','LIKE','DISLIKE','ADD_TO_PLAYLIST','REPEAT_MODE','VIDEO_INFO','CHAT','PLAYBACK_QUEUE','SHARE','SEEK_INTERVAL','VIDEO_ZOOM','VIDEO_ROTATE','VIDEO_FLIP','SOUND_OFF','AFR')
OLD_DEFAULT = ('SEARCH','PIP','SCREEN_DIMMING','VIDEO_SPEED','VIDEO_STATS','OPEN_CHANNEL','SUBTITLES','SUBSCRIBE','LIKE','DISLIKE','ADD_TO_PLAYLIST','PLAY_PAUSE','REPEAT_MODE','NEXT','PREVIOUS','HIGH_QUALITY','VIDEO_INFO','CHAT')

def once(s,old,new):
    if s.count(old)!=1: raise ValueError('Missing or ambiguous anchor: '+old[:100])
    return s.replace(old,new,1)

def require(s,*anchors):
    for a in anchors:
        if a not in s: raise ValueError('Missing anchor: '+a[:100])

def mask(names):
    return ' |\n            '.join('PLAYER_BUTTON_'+n for n in names)

def prefs(s):
    require(s,'mPlayerButtons = Helpers.parseInt(split, 13, PLAYER_BUTTON_DEFAULT);','mPlayerButtons &= ~playerButtons;', 'mPlayerButtons |= playerButtons;')
    for n in ESSENTIAL+OPTIONAL:
        require(s,'public static final int PLAYER_BUTTON_'+n+' =')
    m=re.search(r'public static final int PLAYER_BUTTON_DEFAULT\s*=\s*([^;]+);',s)
    if not m or re.findall(r'PLAYER_BUTTON_([A-Z_]+)',m[1])!=list(OLD_DEFAULT):
        raise ValueError('Unexpected default button mask')
    s=once(s,m[0], 'public static final int PLAYER_BUTTON_DEFAULT = '+mask(ESSENTIAL)+';\n'
           '    private static final int DEO_OPTIONAL_PLAYER_BUTTONS = '+mask(OPTIONAL)+';')
    return once(s,'    public boolean isPlayerButtonEnabled(int menuItems) {', '''    // Apply only when the user explicitly selects the compact controls preset.
    // Existing profiles retain their button mask unless they select this option.
    public void applyDeoSimplePlayerButtons() {
        mPlayerButtons = (mPlayerButtons & ~DEO_OPTIONAL_PLAYER_BUTTONS) | PLAYER_BUTTON_DEFAULT;
        persistData();
    }

    public boolean isPlayerButtonEnabled(int menuItems) {''')

def action_block(s,flag):
    pattern=r'        if \(mPlayerTweaksData\.isPlayerButtonEnabled\(PlayerTweaksData\.PLAYER_BUTTON_'+flag+r'\)\) \{\n[^\n]+\n        \}\n'
    matches=re.findall(pattern,s)
    if len(matches)!=1: raise ValueError('Unexpected player action: '+flag)
    return matches[0]

def glue(s):
    require(s,'protected void onCreatePrimaryActions(ArrayObjectAdapter adapter)', 'protected void onCreateSecondaryActions(ArrayObjectAdapter adapter)', 'super.onCreatePrimaryActions(adapter);','super.onCreateSecondaryActions(adapter);','checkShortActionDisabled(action)','checkLongActionDisabled(action)')
    # Reorder within existing rows, not across rows; keep all action IDs and checks.
    repeat=action_block(s,'REPEAT_MODE'); speed=action_block(s,'VIDEO_SPEED')
    s=once(s,repeat+speed,speed+repeat)
    quality=action_block(s,'HIGH_QUALITY'); captions=action_block(s,'SUBTITLES')
    s=once(s,captions,'')
    s=once(s,quality,quality+captions)
    return s

def settings(s):
    require(s,'mPlayerTweaksData.setPlayerButtonEnabled(pair[1]);','mPlayerTweaksData.setPlayerButtonDisabled(pair[1]);','settingsPresenter.appendCheckedCategory(getContext().getString(R.string.player_buttons), options);')
    return once(s,'        appendPlayerButtonsCategory(settingsPresenter);', '''        settingsPresenter.appendSingleButton(UiOptionItem.from(
                getContext().getString(R.string.deo_simple_player_apply), optionItem -> {
                    mPlayerTweaksData.applyDeoSimplePlayerButtons();
                    MessageHelpers.showLongMessage(getContext(), R.string.deo_simple_player_applied);
                }));
        appendPlayerButtonsCategory(settingsPresenter);''')

def resources(lang):
    labels=('Use simple player controls','Simple controls saved. Reopen the player and settings to refresh. Customize buttons in Player buttons.') if lang=='values' else ('Guna kawalan pemain ringkas','Kawalan ringkas disimpan. Buka semula pemain dan tetapan untuk menyegarkan paparan. Pilih butang dalam tetapan butang pemain.')
    out='<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="deo_simple_player_apply">'+labels[0]+'</string>\n    <string name="deo_simple_player_applied">'+labels[1]+'</string>\n</resources>\n'
    ET.fromstring(out); return out.encode()

def plan(root):
    sys.path.insert(0,str(root/'deo-update'))
    from version import read_version
    if read_version(root)!=(2505,'1.8.1'): raise ValueError('Expected Deo TV 1.8.1 / 2505')
    for f,tokens in {'.github/workflows/build-deo.yml':['contents: write','python3 deo-update/publish.py'],'deo-update/publish.py':["REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'"]}.items():
        require((root/f).read_text(),*tokens)
    changes={}
    def change(path,fn):
        p=root/path; raw=p.read_bytes(); nl='\r\n' if b'\r\n' in raw else '\n'; changes[p]=fn(raw.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    change(GLUE,glue); change(PREFS,prefs); change(SETTINGS,settings)
    change(GRADLE,lambda s:once(once(s,'versionCode 2505','versionCode 2506'),'versionName "1.8.1"','versionName "1.8.2"'))
    def readme(s):
        for a,b in [('1.8.1 Aurora UX 2.0 — Simple Home','1.8.2 Aurora UX 2.0 — Simple Video Player'),('Deo_TV_1.8.1_release_universal.apk','Deo_TV_1.8.2_release_universal.apk'),('`1.8.1`; version code: `2505`','`1.8.2`; version code: `2506`')]: s=once(s,a,b)
        return s
    change(Path('README.md'),readme)
    change(Path('CHANGELOG.md'),lambda s:once(s,'# Changelog\n','# Changelog\n\n## 1.8.2 — Aurora UX 2.0 / Simple Video Player\n- Compact default controls for profiles without saved button preferences.\n- Optional compact preset for existing profiles; original button customization remains available.\n- Prioritize speed and captions within their existing control rows. No intended playback or safety logic changes. Android TV testing pending.\n'))
    for lang in ('values','values-ms'):
        p=root/RES/lang/'deo_simple_player.xml'
        if p.exists(): raise ValueError('Resource already exists: '+str(p))
        changes[p]=resources(lang)
    return changes

def main():
    p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); a=p.parse_args()
    try:
        changes=plan(Path.cwd())
        if not a.check:
            for f,b in changes.items(): f.parent.mkdir(parents=True,exist_ok=True); f.write_bytes(b)
        print(('Validated' if a.check else 'Updated')+f' {len(changes)} files; existing signing, updater and playback logic unchanged.')
    except (ValueError,OSError,ImportError) as e: raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__': main()
