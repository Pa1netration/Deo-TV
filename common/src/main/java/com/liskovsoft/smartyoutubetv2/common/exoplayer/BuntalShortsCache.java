package com.liskovsoft.smartyoutubetv2.common.exoplayer;

import android.content.Context;
import android.net.Uri;
import android.os.SystemClock;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.source.dash.manifest.AdaptationSet;
import com.google.android.exoplayer2.source.dash.manifest.DashManifest;
import com.google.android.exoplayer2.source.dash.manifest.DashManifestParser2;
import com.google.android.exoplayer2.source.dash.manifest.Representation;
import com.google.android.exoplayer2.upstream.DataSource;
import com.google.android.exoplayer2.upstream.DataSpec;
import com.google.android.exoplayer2.upstream.FileDataSourceFactory;
import com.google.android.exoplayer2.upstream.cache.CacheDataSource;
import com.google.android.exoplayer2.upstream.cache.CacheDataSourceFactory;
import com.google.android.exoplayer2.upstream.cache.CacheKeyFactory;
import com.google.android.exoplayer2.upstream.cache.CacheDataSinkFactory;
import com.google.android.exoplayer2.upstream.cache.LeastRecentlyUsedCacheEvictor;
import com.google.android.exoplayer2.upstream.cache.SimpleCache;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.sharedutils.mylogger.Log;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Best effort, bounded prefix cache. No extra player/decoder. */
public final class BuntalShortsCache {
    private static final String TAG = "BuntalShortsCache";
    private static final long CACHE_BYTES = 16L * 1024 * 1024;
    private static final int VIDEO_BYTES = 2 * 1024 * 1024;
    private static final int AUDIO_BYTES = 512 * 1024;
    private static final long DEADLINE_MS = 8000;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static volatile SimpleCache sCache;
    // Identity matching preserves exact-URL reuse for several queued Shorts.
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
    }

    // SmartTube's ExoPlayer fork adds maxDownloadParallelSegments().
    // Both the writer and reader must use the same exact-URL key policy.
    private static final CacheKeyFactory EXACT_URL_CACHE_KEYS = new CacheKeyFactory() {
        @Override
        public String buildCacheKey(DataSpec spec) {
            return spec.uri.toString();
        }

        @Override
        public int maxDownloadParallelSegments() {
            return 1;
        }
    };

    private BuntalShortsCache() {}

    public static Future<?> warm(Context context, MediaItemFormatInfo format, String videoFormatId,
                                 String audioFormatId, int preferredSize) {
        Context app = context.getApplicationContext();
        return WORKER.submit(() -> {
            try {
                if (Thread.currentThread().isInterrupted()) return;
                DashManifest manifest = new DashManifestParser2().parse(format);
                if (manifest == null || manifest.dynamic || manifest.getPeriodCount() == 0) return;
                Representation video = null, audio = null;
                long videoScore = Long.MAX_VALUE, audioScore = Long.MAX_VALUE;
                for (AdaptationSet set : manifest.getPeriod(0).adaptationSets) {
                    for (Representation rep : set.representations) {
                        // Only static, single-file HTTP(S) representations. Skip DRM and segmented variants.
                        if (!(rep instanceof Representation.SingleSegmentRepresentation) || rep.baseUrl == null ||
                                rep.format.drmInitData != null || !"https".equals(Uri.parse(rep.baseUrl).getScheme())) continue;
                        if (set.type == C.TRACK_TYPE_VIDEO) {
                            int size = Math.min(rep.format.width, rep.format.height);
                            if (size <= 0) continue;
                            long score = videoFormatId != null && videoFormatId.equals(rep.format.id) ? -1 :
                                    Math.abs((long) size - preferredSize);
                            if (score < videoScore) { video = rep; videoScore = score; }
                        } else if (set.type == C.TRACK_TYPE_AUDIO) {
                            long score = audioFormatId != null && audioFormatId.equals(rep.format.id) ? -1 :
                                    Math.abs((long) rep.format.bitrate - 128000);
                            if (score < audioScore) { audio = rep; audioScore = score; }
                        }
                    }
                }
                if (video == null || audio == null || Thread.currentThread().isInterrupted()) return;
                if (sCache == null) sCache = new SimpleCache(new File(app.getCacheDir(), "buntal-short-prefix-v1"),
                        new LeastRecentlyUsedCacheEvictor(CACHE_BYTES));
                DataSource.Factory upstream = new ExoMediaSourceFactory(app).buildBuntalPrefetchDataSource();
                DataSource.Factory writer = new CacheDataSourceFactory(sCache, upstream, new FileDataSourceFactory(),
                        new CacheDataSinkFactory(sCache, 1024 * 1024), CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR,
                        null, EXACT_URL_CACHE_KEYS);
                // The original format object is reused only after safety verification, so URLs match exactly.
                rememberFormat(format);
                long deadline = SystemClock.elapsedRealtime() + DEADLINE_MS;
                int audioBytes = fetch(writer, audio, AUDIO_BYTES, deadline);
                int videoBytes = fetch(writer, video, VIDEO_BYTES, deadline);
                Log.d(TAG, "Short prefix read: audio=%s video=%s", audioBytes, videoBytes);
            } catch (Exception e) {
                // Any miss/error falls back to the regular source; don't fail playback.
                Log.d(TAG, "Short prefetch unavailable: %s", e.getClass().getSimpleName());
            }
        });
    }

    private static int fetch(DataSource.Factory factory, Representation rep, int bytes, long deadline) throws IOException {
        if (Thread.currentThread().isInterrupted() || SystemClock.elapsedRealtime() >= deadline) return 0;
        DataSource source = factory.createDataSource();
        try {
            source.open(new DataSpec(Uri.parse(rep.baseUrl), 0, bytes, null));
            byte[] buffer = new byte[32 * 1024];
            int remaining = bytes;
            while (remaining > 0 && !Thread.currentThread().isInterrupted() && SystemClock.elapsedRealtime() < deadline) {
                int read = source.read(buffer, 0, Math.min(buffer.length, remaining));
                if (read <= 0) break;
                remaining -= read;
            }
            return bytes - remaining;
        } finally { source.close(); }
    }

    /** Read-only cache; exact URLs only. Never block playback on a writer or cache miss. */
    static DataSource.Factory playbackFactory(MediaItemFormatInfo format, DataSource.Factory upstream) {
        SimpleCache cache = sCache;
        if (cache == null || !hasWarmFormat(format)) return upstream;
        Log.d(TAG, "Short prefix cache selected (hit not guaranteed)");
        return new CacheDataSourceFactory(cache, upstream, new FileDataSourceFactory(), null,
                CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR, null, EXACT_URL_CACHE_KEYS);
    }
}
