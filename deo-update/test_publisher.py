#!/usr/bin/env python3
import hashlib,json,os,tempfile,unittest
from pathlib import Path
from unittest.mock import patch
import publish
from version import read_version

class PublisherTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.addCleanup(self.tmp.cleanup)
        self.prev=Path.cwd(); os.chdir(self.tmp.name); self.addCleanup(os.chdir,self.prev)
        Path('smarttubetv').mkdir(); Path('buntal-output').mkdir(); Path('LICENSE').write_text('Test license')
        self.gradle=Path('smarttubetv/build.gradle'); self.gradle.write_text('versionCode 2501\nversionName "1.7"\napplicationId "org.deotv.stable"\n')
        self.apk=Path('buntal-output/Deo_TV_1.7_release_universal.apk'); self.apk.write_bytes(b'test APK fixture, not a real APK')
        self.sha=Path('buntal-output/SHA256.txt'); self.sha.write_text(hashlib.sha256(self.apk.read_bytes()).hexdigest()+'  '+self.apk.name+'\n')
        self.signing=Path('buntal-output/SIGNING.txt'); self.signing.write_text("package: name='org.deotv.stable' versionCode='2501' versionName='1.7'\n")
    def call(self,codes=(),private=False,ref='refs/heads/main'):
        pages=json.dumps([{'tag_name':f'build-{n}','draft':False,'prerelease':False} for n in codes])
        repo=json.dumps({'full_name':publish.REPO,'private':private,'archived':False})
        with patch.dict(os.environ,{'GITHUB_REF':ref,'GH_TOKEN':'fixture','GITHUB_REPOSITORY':publish.REPO,'GITHUB_SHA':'a'*40}), patch.object(publish,'gh',side_effect=[repo,pages]),patch.object(publish.subprocess,'run') as run:
            publish.main(); return run
    def test_first(self):
        run=self.call(); run.assert_called_once(); meta=json.loads(Path('buntal-output/update.json').read_text()); self.assertEqual(meta['versionCode'],2501); self.assertEqual(meta['sha256'],hashlib.sha256(self.apk.read_bytes()).hexdigest())
    def test_newer(self): self.call([2500]).assert_called_once()
    def test_equal(self): self.call([2501]).assert_not_called()
    def test_older(self): self.call([2502]).assert_not_called()
    def test_bad_checksum(self):
        self.sha.write_text('invalid'); self.assertRaises(ValueError,self.call)
    def test_bad_package(self):
        self.signing.write_text('wrong package'); self.assertRaises(ValueError,self.call)
    def test_private(self): self.assertRaises(ValueError,self.call,private=True)
    def test_branch(self): self.assertRaises(ValueError,self.call,ref='refs/heads/test')
    def test_pages(self):
        self.assertEqual(publish.release_codes('[{"tag_name":"build-2500","draft":false,"prerelease":false}][{"tag_name":"build-2501","draft":false,"prerelease":false}]'),[2500,2501])
    def test_legacy_release(self):
        self.assertEqual(publish.release_codes('[{"tag_name":"v1.4.1","draft":false,"prerelease":false},{"tag_name":"build-2501","draft":false,"prerelease":false}]'),[2501])
    def test_invalid_build_tag(self):
        self.assertRaises(ValueError,publish.release_codes,'[{"tag_name":"build-invalid","draft":false,"prerelease":false}]')
    def test_future_version(self):
        self.gradle.write_text('versionCode 2502\nversionName "1.7.1"\napplicationId "org.deotv.stable"\n'); self.assertEqual(read_version(),(2502,'1.7.1'))
    def test_duplicate_code(self):
        with self.gradle.open('a') as f: f.write('versionCode 2502\n')
        self.assertRaises(ValueError,read_version)
if __name__=='__main__': unittest.main()
