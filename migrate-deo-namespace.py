#!/usr/bin/env python3
"""Relocate first-party Java/Kotlin namespaces only in the CI staging tree."""
import argparse
import os
import re
from pathlib import Path
import xml.etree.ElementTree as ET

OLD = 'com.liskovsoft.smartyoutubetv2'
NEW = 'org.deotv'
OWN = ('smarttubetv', 'common')
WORKERS = ('LocalDriveBackupWorker', 'GDriveBackupWorker', 'RemoteControlWorker')
EXT = {'.java', '.kt', '.xml', '.pro', '.gradle', '.properties', '.aidl', '.json', '.kts', '.cfg', '.txt'}
SKIP = {'.git', '.gradle', 'build', '.idea', 'node_modules', 'buntal-output', 'deo-unsigned'}

def fail(msg):
    raise SystemExit('Namespace migration stopped: ' + msg)

def walk(base):
    for folder, dirs, files in os.walk(base):
        dirs[:] = [x for x in dirs if x not in SKIP and not (Path(folder)/x).is_symlink()]
        for f in files:
            p = Path(folder)/f
            if p.suffix in EXT and not p.is_symlink():
                yield p

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--workspace', required=True, type=Path)
    parser.add_argument('--check', action='store_true')
    a = parser.parse_args()
    root = a.workspace.resolve()
    gradle = (root/'smarttubetv/build.gradle').read_text()
    codes = re.findall(r'(?m)^\s*versionCode\s+(\d+)\s*$', gradle)
    names = re.findall(r'(?m)^\s*versionName\s+"[0-9]+(?:\.[0-9]+){1,3}"\s*$', gradle)
    if len(codes) != 1 or len(names) != 1 or int(codes[0]) < 2501: fail('invalid Deo release version')
    for token in ('applicationId "org.deotv.stable"',):
        if gradle.count(token) != 1: fail('unexpected Gradle baseline: ' + token)
    oldb, newb = OLD.encode(), NEW.encode()
    planned = {}
    moves = []
    classes = 0
    for module in OWN:
        base = root/module
        for p in walk(base):
            data = p.read_bytes()
            if oldb not in data: continue
            updated = data.replace(oldb, newb)
            rel = p.relative_to(root).as_posix()
            if rel.endswith('/prefs/HiddenPrefs.java'):
                key = b'HiddenPrefs.class.getName()'
                if updated.count(key) != 1: fail('HiddenPrefs storage key changed')
                updated = updated.replace(key, ('"'+OLD+'.common.prefs.HiddenPrefs"').encode())
            if rel == 'smarttubetv/src/main/AndroidManifest.xml':
                anchor = b'<!-- Alt app launcher icon -->'
                if updated.count(anchor) != 1: fail('launcher alias anchor missing')
                alias = ('<!-- Compatibility for explicit shortcuts from Deo TV 1.5. -->\n        '
                         '<activity-alias android:name="'+OLD+'.tv.ui.main.SplashActivity"\n'
                         '                        android:exported="true"\n'
                         '                        android:targetActivity="'+NEW+'.tv.ui.main.SplashActivity" />\n\n        ').encode()
                updated = updated.replace(anchor, alias+anchor)
            if p.suffix == '.xml':
                try: ET.fromstring(updated)
                except ET.ParseError as e: fail(f'{rel}: {e}')
            if p.suffix in ('.java', '.kt'):
                decl = re.search(rb'(?m)^\s*package\s+([^;\s]+)', data)
                if decl and decl.group(1).startswith(oldb+b'.'):
                    classes += 1
            planned[p] = updated
        # Move complete namespace trees so file paths and declarations agree.
        for src in (base/'src').iterdir():
            for lang in ('java','kotlin'):
                old_dir = src/lang/Path(*OLD.split('.'))
                if not old_dir.is_dir(): continue
                new_dir = src/lang/Path(*NEW.split('.'))
                if new_dir.exists(): fail(f'target already exists: {new_dir}')
                moves.append((old_dir,new_dir))
    if classes < 300 or len(moves) < 2: fail('incomplete source trees')
    # Do not silently change external library namespaces or dependencies.
    # Comments in the two known vendored files do not form a dependency.
    allowed = {'leanback-1.0.0/src/main/java/androidx/leanback/widget/GridLayoutManager.java',
               'chatkit/src/main/res/layout/item_incoming_text_message.xml'}
    for base in root.iterdir():
        if not base.is_dir() or base.name in OWN or base.name in SKIP or base.name.startswith('.') or base.name == 'safety-tests': continue
        for p in walk(base):
            if oldb not in p.read_bytes(): continue
            rel = p.relative_to(root).as_posix()
            if rel in allowed:
                lines = [l.strip() for l in p.read_bytes().splitlines() if oldb in l]
                if all(l.startswith((b'//',b'<!--')) for l in lines): continue
            fail(f'unreviewed reference outside app modules: {rel}')
    worker_dir = root/'common/src/main/java'/Path(*OLD.split('.'))/'common/misc'
    for name in WORKERS:
        p = worker_dir/(name+'.java')
        if p not in planned or not re.search(rb'public\s+class\s+'+name.encode()+rb'\s+extends\s+Worker\b', planned[p]):
            fail(f'unexpected worker definition: {name}')
    print(f'Namespace plan: {len(planned)} files, {classes} Java/Kotlin declarations, {len(moves)} source trees; 3 compatibility workers')
    if a.check: return
    for p,data in planned.items(): p.write_bytes(data)
    for old_dir,new_dir in moves:
        new_dir.parent.mkdir(parents=True,exist_ok=True)
        old_dir.rename(new_dir)
    worker_dir.mkdir(parents=True,exist_ok=True)
    for name in WORKERS:
        (worker_dir/(name+'.java')).write_text(f'''package {OLD}.common.misc;

// Compatibility for WorkManager jobs persisted by Deo TV 1.5.
public class {name} extends {NEW}.common.misc.{name} {{
    public {name}(android.content.Context context, androidx.work.WorkerParameters params) {{
        super(context, params);
    }}
}}
''')
    print('Namespace migration complete; legacy storage key, explicit launcher alias and worker shims retained.')

if __name__ == '__main__': main()
