#!/usr/bin/env python3
"""Combined HUD and three-Short prefix preloading migration. No extra version bump."""
import argparse
from pathlib import Path
import sys
from deo183_hud import plan as hud_plan, require, once, HUD, PLAYER, GRADLE

COMMON = Path('common/src/main/java/com/liskovsoft/smartyoutubetv2/common')
LOADER = COMMON / 'app/models/playback/controllers/VideoLoaderController.java'
CACHE = COMMON / 'exoplayer/BuntalShortsCache.java'
FACTORY = COMMON / 'exoplayer/ExoMediaSourceFactory.java'
WARM_BLOCK = (Path(__file__).resolve().parent / 'deo183-warm-block.txt').read_text()

def loader(s):
    require(s, 'private Disposable mBuntalWarmAction;', 'private Video mBuntalWarmTarget;',
            'private MediaItemFormatInfo mBuntalWarmFormat;', 'private long mBuntalWarmTime;',
            'private int mBuntalWarmAttempts;', 'private boolean canWarmShort(Video video)',
            'verifiedFormat(next).subscribeOn(Schedulers.io())', 'BuntalShortsCache.warm(getContext(), format,',
            'private Single<MediaItemFormatInfo> verifiedFormat(Video video)', 'service.allowRestrictedVideos(false);',
            'ContentSafetyPolicy.canPlay(metadata.getTitle(),',
            'rejectPlayback(requestedPlayer, R.string.content_safety_blocked);',
            'private static Video findAdjacentShort(VideoGroup group, Video current, boolean forward)',
            'clearBuntalWarm();\n        mShortContinuationVideo = null;')
    start = '    private Disposable mBuntalWarmAction;'
    end = '    private final Runnable mReloadVideo = () -> {'
    if s.count(start) != 1 or s.count(end) != 1 or s.index(start) >= s.index(end):
        raise ValueError('Unexpected warm block boundaries')
    old = s[s.index(start):s.index(end)]
    require(old, 'mBuntalWarmVideoId', 'public void onPause()', 'public void onBuffering()', 'public void onPlay()',
            '!getGeneralData().isChildModeEnabled()', '!getPlayer().isEngineBlocked()', 'ContentSafetyPolicy.isRisky(')
    s = once(s, old, WARM_BLOCK)
    s = once(s, '        cancelBuntalWarmWork();\n        if (item == null || item != mBuntalWarmTarget) clearBuntalWarm();\n        mBuntalWarmAttempts = 0;',
             '        cancelBuntalWarmWork();\n        mBuntalWarmFailed.clear();\n        if (item == null || !item.belongsToShorts() || item.isContentBlocked() || getGeneralData().isChildModeEnabled()) {\n            clearBuntalWarm();\n        } else {\n            retainWarmShorts(item, true);\n        }')
    s = once(s, '        MediaItemFormatInfo warm = mBuntalWarmTarget == video && video.videoId.equals(mBuntalWarmVideoId) && mBuntalWarmFormat != null &&\n                android.os.SystemClock.elapsedRealtime() - mBuntalWarmTime < 45_000 ? mBuntalWarmFormat : null;\n        clearBuntalWarm();',
             '        cancelBuntalWarmWork();\n        WarmShort entry = canWarmShort(video) ? findWarmShort(video) : null;\n        MediaItemFormatInfo warm = entry == null ? null : entry.format;\n        if (canWarmShort(video)) retainWarmShorts(video, false);\n        else clearBuntalWarm();')
    require(s, 'mFormatInfoAction = (warm != null ? Single.just(warm) : verifiedFormat(video))',
            'formatInfo.isUnplayable() || video.isContentBlocked()', 'ContentSafetyPolicy.isRisky(formatInfo.getDescription(), formatInfo.getPlayabilityReason())')
    return s

def cache(s):
    require(s, 'Executors.newSingleThreadExecutor()', 'CACHE_BYTES = 16L * 1024 * 1024;',
            'VIDEO_BYTES = 2 * 1024 * 1024;', 'AUDIO_BYTES = 512 * 1024;', 'DEADLINE_MS = 8000;',
            'return spec.uri.toString();', 'rep.format.drmInitData != null',
            'new LeastRecentlyUsedCacheEvictor(CACHE_BYTES)', 'CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR')
    s = once(s, '    private static volatile MediaItemFormatInfo sWarmFormat;', '''    // Identity matching preserves exact-URL reuse for several queued Shorts.
    private static final java.util.ArrayList<MediaItemFormatInfo> WARM_FORMATS = new java.util.ArrayList<>();
    private static synchronized void rememberFormat(MediaItemFormatInfo format) {
        for (int i = WARM_FORMATS.size() - 1; i >= 0; i--) {
            if (WARM_FORMATS.get(i) == format) WARM_FORMATS.remove(i);
        }
        WARM_FORMATS.add(format);
        while (WARM_FORMATS.size() > 6) WARM_FORMATS.remove(0);
    }
    private static synchronized boolean hasWarmFormat(MediaItemFormatInfo format) {
        for (MediaItemFormatInfo entry : WARM_FORMATS) if (entry == format) return true;
        return false;
    }''')
    s = once(s, '                sWarmFormat = format;', '                rememberFormat(format);')
    s = once(s, '        if (cache == null || sWarmFormat != format) return upstream;',
             '        if (cache == null || !hasWarmFormat(format)) return upstream;\n        Log.d(TAG, "Short prefix cache selected (hit not guaranteed)");')
    s = once(s, '                fetch(writer, audio, AUDIO_BYTES, deadline);\n                fetch(writer, video, VIDEO_BYTES, deadline);',
             '                int audioBytes = fetch(writer, audio, AUDIO_BYTES, deadline);\n                int videoBytes = fetch(writer, video, VIDEO_BYTES, deadline);\n                Log.d(TAG, "Short prefix read: audio=%s video=%s", audioBytes, videoBytes);')
    s = once(s, 'private static void fetch(DataSource.Factory factory, Representation rep, int bytes, long deadline) throws IOException {',
             'private static int fetch(DataSource.Factory factory, Representation rep, int bytes, long deadline) throws IOException {')
    s = once(s, 'if (Thread.currentThread().isInterrupted() || SystemClock.elapsedRealtime() >= deadline) return;',
             'if (Thread.currentThread().isInterrupted() || SystemClock.elapsedRealtime() >= deadline) return 0;')
    s = once(s, '                remaining -= read;\n            }\n        } finally { source.close(); }',
             '                remaining -= read;\n            }\n            return bytes - remaining;\n        } finally { source.close(); }')
    return s

def plan(root):
    sys.path.insert(0,str(root/'deo-update'))
    from version import read_version
    baseline = read_version(root)
    if baseline not in ((2506,'1.8.2'), (2507,'1.8.3')):
        raise ValueError('Expected Deo TV 1.8.2 / 2506 or original 1.8.3 / 2507')
    changes = hud_plan(root) if baseline == (2506,'1.8.2') else {}
    if baseline == (2507,'1.8.3'):
        require((root/HUD).read_text(), 'mTitle.setMaxLines(2);', 'mAuthor = text(15, 0xFFE0E0E0, false);',
                'setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);')
        require((root/PLAYER).read_text(), '!video.isContentBlocked() && hud.updateGutters(root, surface)',
                '!GeneralData.instance(root.getContext()).isChildModeEnabled()')
        require((root/'.github/workflows/build-deo.yml').read_text(),'contents: write','python3 deo-update/publish.py')
        require((root/'deo-update/publish.py').read_text(),"REPO='Pa1netration/Deo-TV'","ID='org.deotv.stable'")
        require((root/'README.md').read_text(),'1.8.3 Aurora UX 2.0 — Simple Shorts Experience')
    require((root/FACTORY).read_text(), 'BuntalShortsCache.playbackFactory(')
    def change(path, fn):
        p = root/path
        data = changes.get(p, p.read_bytes())
        nl = '\r\n' if b'\r\n' in data else '\n'
        changes[p] = fn(data.decode().replace('\r\n','\n')).replace('\n',nl).encode()
    change(LOADER,loader)
    change(CACHE,cache)
    heading = '## 1.8.3 — Aurora UX 2.0 / Simple Shorts Experience\n'
    change(Path('CHANGELOG.md'),lambda s:once(s, heading, heading + '- Rolling preload of up to three verified upcoming Shorts (DASH audio/video prefixes; single worker, bounded cache, best effort).\n'))
    return changes

def main():
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');a=p.parse_args()
    try:
        changes=plan(Path.cwd())
        if not a.check:
            for f,b in changes.items(): f.write_bytes(b)
        print(('Validated' if a.check else 'Updated')+f' {len(changes)} files. Shorts HUD + rolling prefix preload. Version 1.8.3 / 2507.')
    except (ValueError,OSError,ImportError) as e:
        raise SystemExit('Migration stopped: '+str(e))
if __name__=='__main__':main()
