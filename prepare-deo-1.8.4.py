#!/usr/bin/env python3
"""Guarded Simple Settings migration. Supports Deo TV 1.8.3 or locally applied original 1.8.4."""
import argparse
import hashlib
from pathlib import Path
import re
import xml.etree.ElementTree as ET

BASE = Path('common/src/main/java/com/liskovsoft/smartyoutubetv2/common')
MANAGER = BASE/'misc/AppDataSourceManager.java'
GRID = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/browse/settings/SettingsGridFragment.java')
GRADLE = Path('smarttubetv/build.gradle')
NAV = Path('smarttubetv/src/main/java/com/liskovsoft/smartyoutubetv2/tv/ui/browse/BrowseFragment.java')
RES = Path('common/src/main/res')
PRIMARY = ['settings_accounts','settings_player','settings_language_country','settings_main_ui','subtitle_category_title','settings_search','settings_general']
ADVANCED = ['settings_remote_control','auto_frame_rate','content_block_provider','dearrow_provider','app_backup_restore']

def require(s,*anchors):
    for a in anchors:
        if a not in s: raise ValueError('Missing anchor: '+a)

def once(s,a,b):
    if s.count(a)!=1: raise ValueError('Missing or ambiguous anchor: '+a[:100])
    return s.replace(a,b,1)

def manager(s):
    start='        List<SettingsItem> settingItems = new ArrayList<>();\n'
    about='        if (Helpers.equalsAny(context.getPackageName(), Utils.KNOWN_PACKAGES)) {'
    require(s,start,about,'        return settingItems;','public VideoPreset[] getVideoPresets()')
    if s.count(start)!=1 or s.count(about)!=1: raise ValueError('Ambiguous settings list')
    i=s.index(start)+len(start); j=s.index(about)
    old=s[i:j]
    # The original lambda contains literal parentheses; preserve every original route and icon.
    pattern=r'        settingItems\.add\(new SettingsItem\(\s*context\.getString\(R\.string\.(\w+)\), \(\) -> [^\n]+\)\);\n'
    matches=list(re.finditer(pattern,old))
    blocks={m[1]:m[0] for m in matches}
    if len(matches)!=12 or set(blocks)!=set(PRIMARY+ADVANCED): raise ValueError('Unexpected settings categories')
    remainder=re.sub(pattern,'',old)
    if re.sub(r'(?m)^\s*//[^\n]*','',remainder).strip(): raise ValueError('Unrecognized statements in settings list')
    # Retain about condition and both existing update routes without modification.
    ret='        return settingItems;\n    }'
    if s.count(ret)!=1: raise ValueError('Unexpected return')
    new='\n'+''.join(blocks[k] for k in PRIMARY)+'\n'
    s=s[:i]+new+s[j:]
    s=once(s,ret,'''        settingItems.add(new SettingsItem(
                context.getString(R.string.deo_settings_advanced), () -> showDeoAdvancedSettings(context), R.drawable.settings_app));
        return settingItems;
    }

    private void showDeoAdvancedSettings(Context context) {
        List<SettingsItem> settingItems = new ArrayList<>();
        // Keep all original technical routes. The grid's existing password check protects entry.
'''+''.join(blocks[k] for k in ADVANCED)+'''        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        for (SettingsItem item : settingItems) {
            dialog.appendSingleButton(UiOptionItem.from(item.title, option -> item.onClick.run()));
        }
        dialog.showDialog(context.getString(R.string.deo_settings_advanced));
    }''')
    return once(s,'import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;', '''import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;''')

def original_plan(root):
    changes={}
    def change(rel,fn):
        p=root/rel; raw=p.read_bytes(); nl='\r\n' if b'\r\n' in raw else '\n'
        changes[p]=fn(raw.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    require((root/GRADLE).read_text(),'applicationId "org.deotv.stable"','versionCode 2507','versionName "1.8.3"')
    require((root/'.github/workflows/build-deo.yml').read_text(),'contents: write','python3 deo-update/publish.py')
    require((root/'deo-update/publish.py').read_text(),"REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'")
    require((root/GRID).read_text(),'getSettingsPassword()','SimpleEditDialog.showPassword(', 'Utils.passwordMatch(password, newValue)', '((SettingsItem) item).onClick.run();')
    require((root/BASE/'app/models/playback/controllers/VideoLoaderController.java').read_text(),'retainWarmShorts(', 'findWarmShort(')
    require((root/BASE/'exoplayer/BuntalShortsCache.java').read_text(),'WARM_FORMATS','hasWarmFormat(')
    require((root/BASE/'app/presenters/AppDialogPresenter.java').read_text(),'public void appendSingleButton(OptionItem optionItem)', 'public void showDialog(CharSequence dialogTitle)')
    change(MANAGER,manager)
    change(GRADLE,lambda s:once(once(s,'versionCode 2507','versionCode 2508'),'versionName "1.8.3"','versionName "1.8.4"'))
    def readme(s):
        for a,b in [('1.8.3 Aurora UX 2.0 — Simple Shorts Experience','1.8.4 Aurora UX 2.0 — Simple Settings'),('Deo_TV_1.8.3_release_universal.apk','Deo_TV_1.8.4_release_universal.apk'),('`1.8.3`; version code: `2507`','`1.8.4`; version code: `2508`')]: s=once(s,a,b)
        return s
    change(Path('README.md'),readme)
    change(Path('CHANGELOG.md'),lambda s:once(s,'# Changelog\n','# Changelog\n\n## 1.8.4 — Aurora UX 2.0 / Simple Settings\n- Nine primary Settings tiles; five existing technical categories under Advanced.\n- Keep account shortcut, existing Settings password gate and About update routes.\n- No intended changes to Safety Engine, playback, preloading or saved preferences. Android TV testing pending.\n'))
    for locale,label in [('values','Advanced'),('values-ms','Lanjutan')]:
        p=root/RES/locale/'deo_simple_settings.xml'
        if p.exists(): raise ValueError('Resource already exists: '+str(p))
        data=f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <string name="deo_settings_advanced">{label}</string>\n</resources>\n'.encode()
        ET.fromstring(data); changes[p]=data
    return changes


def restore_icons(s):
    require(s, 'import android.graphics.drawable.Drawable;', 'import androidx.core.content.ContextCompat;',
            'navParams.setMargins(dp(12), 0, dp(12), 0);', 'scroll.setFillViewport(false);',
            'mDeoNavSlot.setClipChildren(true);', 'mBuntalTabs.requestLayout();')
    i=s.index('    private void rebuildBuntalTabs() {')
    j=s.index('    private void updateBuntalSelection(int id) {', i)
    nav=s[i:j]
    require(nav, 'R.drawable.icon_home', 'R.drawable.icon_shorts', 'R.drawable.icon_kids_home',
            'R.drawable.icon_history', 'tab.setContentDescription(section.getTitle());',
            'mBrowsePresenter.requestBuntalShortsAutoplay(id == MediaGroup.TYPE_SHORTS);',
            'selectSection(indexOf(id), false);', 'pill(0xff374b79, Color.WHITE, 20)',
            'deoGradient(20, false)', 'tab.setTextSize(tier == 0 ? 15 : 14);',
            'View.MeasureSpec.makeMeasureSpec(dp(48), View.MeasureSpec.EXACTLY));')
    # Exact navigation block verified against the user's diagnostic snapshot.
    if hashlib.sha256(nav.encode()).hexdigest() == '1e64c47ee704b074f416b971d437dc0e15df9365b2d8d457d90fbd2a1db74d52':
        return s
    # The initial tab padding can vary or occur in unrelated code. Locate the
    # text-only decoration by its drawable reset instead of a fixed padding value.
    reset = r'tab\.setCompoundDrawables\(\s*null\s*,\s*null\s*,\s*null\s*,\s*null\s*\)\s*;'
    matches = list(re.finditer(reset, nav))
    if len(matches) != 1:
        raise ValueError(f'Expected one text-only tab drawable reset, found {len(matches)}')
    hit = matches[0]
    before = nav[:hit.start()]
    # Keep the original padding statement if present; the new padding takes
    # precedence in the same block, regardless of its original value or spacing.
    nav=before+'''tab.setPadding(dp(8), 0, dp(8), 0);
                Drawable icon = ContextCompat.getDrawable(requireContext(), res);
                if (icon != null) {
                    icon = icon.mutate();
                    icon.setTint(Color.WHITE);
                    icon.setBounds(0, 0, dp(18), dp(18));
                    tab.setCompoundDrawablesRelative(icon, null, null, null);
                    tab.setCompoundDrawablePadding(dp(4));
                }'''+nav[hit.end():]
    # Limit adaptive replacements to the measurement block, not other tabs.
    start=nav.index('tab.setTextSize(tier == 0 ? 15 : 14);')
    end=nav.index('View.MeasureSpec.makeMeasureSpec(dp(48), View.MeasureSpec.EXACTLY));',start)
    fit=nav[start:end]
    fit,n=re.subn(r'int\s+pad\s*=\s*dp\(\s*tier\s*==\s*0\s*\?\s*\d+\s*:\s*\d+\s*\)\s*;', 'int pad = dp(tier == 0 ? 8 : 4);', fit)
    if n!=1: raise ValueError(f'Expected one adaptive padding assignment, found {n}')
    fit=once(fit,'tab.setCompoundDrawablePadding(0);','''Drawable icon = tab.getCompoundDrawablesRelative()[0];
                if (icon != null) {
                    int size = dp(tier == 0 ? 18 : 16);
                    icon.setBounds(0, 0, size, size);
                    // Reapply bounds before measuring so TextView updates drawable width.
                    tab.setCompoundDrawablesRelative(icon, null, null, null);
                }
                tab.setCompoundDrawablePadding(dp(tier == 0 ? 4 : 3));''')
    nav=nav[:start]+fit+nav[end:]
    return s[:i]+nav+s[j:]

def plan(root):
    g=(root/GRADLE).read_text()
    require(g, 'applicationId "org.deotv.stable"')
    if 'versionCode 2507' in g and 'versionName "1.8.3"' in g:
        changes=original_plan(root)
    elif 'versionCode 2508' in g and 'versionName "1.8.4"' in g:
        # Original Simple Settings may already have been applied locally.
        require((root/MANAGER).read_text(), 'private void showDeoAdvancedSettings(Context context)',
                'R.string.deo_settings_advanced', 'dialog.appendSingleButton(UiOptionItem.from(item.title, option -> item.onClick.run()));')
        for locale,label in [('values','Advanced'),('values-ms','Lanjutan')]:
            node=ET.parse(root/RES/locale/'deo_simple_settings.xml').getroot().find("string[@name='deo_settings_advanced']")
            if node is None or node.text != label: raise ValueError('Unexpected Advanced resource: '+locale)
        require((root/GRID).read_text(),'getSettingsPassword()','SimpleEditDialog.showPassword(', 'Utils.passwordMatch(password, newValue)', '((SettingsItem) item).onClick.run();')
        require((root/'.github/workflows/build-deo.yml').read_text(),'contents: write','python3 deo-update/publish.py')
        require((root/'deo-update/publish.py').read_text(),"REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'")
        require((root/BASE/'app/models/playback/controllers/VideoLoaderController.java').read_text(),'retainWarmShorts(', 'findWarmShort(')
        require((root/BASE/'exoplayer/BuntalShortsCache.java').read_text(),'WARM_FORMATS','hasWarmFormat(')
        require((root/'README.md').read_text(),'1.8.4 Aurora UX 2.0 — Simple Settings','`1.8.4`; version code: `2508`')
        changes={}
    else: raise ValueError('Expected 1.8.3 / 2507 or original 1.8.4 / 2508')
    def amend(rel,fn):
        f=root/rel; raw=changes[f] if f in changes else f.read_bytes()
        nl='\r\n' if b'\r\n' in raw else '\n'
        changes[f]=fn(raw.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    amend(NAV,restore_icons)
    def changelog(s):
        base = '- Nine primary Settings tiles; five existing technical categories under Advanced.'
        note = '- Restore icons alongside all four primary navigation labels, with adaptive sizing and bounded scrolling.'
        if s.count(base) != 1: raise ValueError('Missing or ambiguous Settings changelog')
        if s.count(note) == 1:
            if base + '\n' + note not in s: raise ValueError('Unexpected navigation changelog position')
            return s
        if note in s: raise ValueError('Duplicate navigation changelog')
        return once(s, base, base + '\n' + note)
    amend(Path('CHANGELOG.md'), changelog)
    return {f: b for f, b in changes.items() if not f.exists() or f.read_bytes() != b}

def main():
    p=argparse.ArgumentParser(); p.add_argument('--check',action='store_true'); a=p.parse_args()
    try:
        changes=plan(Path.cwd())
        for f in changes: print(f.relative_to(Path.cwd()))
        if not a.check:
            for f,b in changes.items(): f.parent.mkdir(parents=True,exist_ok=True); f.write_bytes(b)
        print(('Validated' if a.check else 'Updated')+f' {len(changes)} files.')
    except (ValueError,OSError,ET.ParseError) as e: raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__': main()
