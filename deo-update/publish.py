#!/usr/bin/env python3
"""Publish only verified release APKs, with monotonic Android version codes."""
import hashlib,json,os,re,subprocess,sys
from pathlib import Path
from version import read_version
REPO='Pa1netration/Deo-TV'
ID='org.deotv.stable'

def gh(*args):
    return subprocess.check_output(['gh',*args],text=True)

def release_codes(raw):
    # gh api --paginate prints consecutive JSON arrays.
    decoder=json.JSONDecoder(); result=[]
    while raw.strip():
        raw=raw.lstrip(); page,n=decoder.raw_decode(raw); raw=raw[n:]
        for r in page:
            if r['draft'] or r['prerelease']: continue
            m=re.fullmatch(r'build-(\d+)',r['tag_name'])
            if not m:
                if r['tag_name'].startswith('build-'): raise ValueError('Invalid Deo build tag')
                continue  # Legacy manual releases are not updater releases.
            result.append(int(m[1]))
    return result

def main():
    if os.environ.get('GITHUB_REF')!='refs/heads/main': raise ValueError('Publish only from main')
    if os.environ.get('GITHUB_REPOSITORY','').lower()!=REPO.lower(): raise ValueError('Unexpected workflow repository')
    if not re.fullmatch(r'[0-9a-f]{40}',os.environ.get('GITHUB_SHA','')): raise ValueError('Missing workflow commit SHA')
    if not os.environ.get('GH_TOKEN'): raise ValueError('Missing workflow GITHUB_TOKEN')
    code,name=read_version(); out=Path('buntal-output')
    apk=out/f'Deo_TV_{name}_release_universal.apk'; signing=out/'SIGNING.txt'; sha_file=out/'SHA256.txt'
    size=apk.stat().st_size
    if not 0<size<=300*1024*1024: raise ValueError('Unexpected APK size')
    with apk.open('rb') as f:
        h=hashlib.sha256()
        for chunk in iter(lambda:f.read(1024*1024),b''): h.update(chunk)
        digest=h.hexdigest()
    if sha_file.read_text().split()!=[digest,apk.name]: raise ValueError('Checksum mismatch')
    expected=f"package: name='{ID}' versionCode='{code}' versionName='{name}'"
    if not any(line.startswith(expected) for line in signing.read_text().splitlines()): raise ValueError('APK identity metadata mismatch')
    repo=json.loads(gh('api',f'repos/{REPO}'))
    if repo['full_name'].lower()!=REPO.lower() or repo['private'] or repo['archived']: raise ValueError('Distribution repo not public or unavailable')
    codes=release_codes(gh('api','--paginate',f'repos/{REPO}/releases?per_page=100'))
    if codes and code<=max(codes):
        print(f'Not publishing: versionCode {code} is not greater than published {max(codes)}. Build artifact remains available.')
        return
    tag=f'build-{code}'
    # No replacement of existing releases or tags; failed draft upload requires manual inspection.
    notes=f'Deo TV {name} · Android versionCode {code}\n\nVerified signed Release APK.'
    log=Path('CHANGELOG.md')
    if log.is_file():
        match=re.search(r'(?m)^##\s+'+re.escape(name)+r'(?:\s|$)[^\n]*\n([\s\S]*?)(?=^##\s|\Z)',log.read_text())
        if match and match[1].strip(): notes+='\n\n'+match[1].strip()[:5000]
    metadata={'schema':1,'package':ID,'versionCode':code,'versionName':name,'size':size,'sha256':digest,'notes':notes}
    meta=out/'update.json'; meta.write_text(json.dumps(metadata,ensure_ascii=False,indent=2)+'\n')
    # gh release create uploads assets to a draft before publishing. No token enters the APK.
    subprocess.run(['gh','release','create',tag,str(apk),str(sha_file),str(signing),str(meta),'LICENSE','--repo',REPO,'--target',os.environ['GITHUB_SHA'],'--title',f'Deo TV {name}','--notes',notes,'--latest'],check=True)
    print(f'Published {REPO} {tag}')
if __name__=='__main__':
    try: main()
    except (OSError,ValueError,subprocess.CalledProcessError) as e:
        sys.exit(f'Deo publishing stopped: {e}')
