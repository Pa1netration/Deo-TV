package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import java.util.concurrent.Future;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.BuntalShortsCache;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import io.reactivex.android.schedulers.AndroidSchedulers;
import java.util.concurrent.TimeUnit;

import com.liskovsoft.smartyoutubetv2.common.safety.ContentSafetyPolicy;

import android.os.Build.VERSION;

import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.mediaserviceinterfaces.ServiceManager;
import com.liskovsoft.mediaserviceinterfaces.data.MediaFormat;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemFormatInfo;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Playlist;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SimpleMediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.disposables.Disposable;

public class VideoLoaderController extends BasePlayerController {
    private static final String TAG = VideoLoaderController.class.getSimpleName();
    private static final int MIN_SHUFFLE_SIZE = 30;
    private final Playlist mPlaylist;
    private Video mPendingVideo;
    private SuggestionsController mSuggestionsController;
    private Disposable mFormatInfoAction;
    private long mSafetyRequest;
    private Video mShortContinuationVideo;
    private long mShortContinuationTime;
    private long mShortContinuationRequest;
    private Disposable mBuntalWarmAction;
    private Future<?> mBuntalWarmBytes;
    private Video mBuntalWarmTarget;
    private String mBuntalWarmVideoId;
    private MediaItemFormatInfo mBuntalWarmFormat;
    private long mBuntalWarmTime;
    private int mBuntalWarmAttempts;
    private final Runnable mBuntalWarmNext = this::warmNextShort;

    private void cancelBuntalWarmWork() {
        Utils.removeCallbacks(mBuntalWarmNext);
        RxHelper.disposeActions(mBuntalWarmAction);
        mBuntalWarmAction = null;
        if (mBuntalWarmBytes != null) mBuntalWarmBytes.cancel(true);
        mBuntalWarmBytes = null;
    }

    private void clearBuntalWarm() {
        cancelBuntalWarmWork();
        mBuntalWarmTarget = null;
        mBuntalWarmVideoId = null;
        mBuntalWarmFormat = null;
        mBuntalWarmTime = 0;
        mBuntalWarmAttempts = 0;
    }

    private boolean canWarmShort(Video video) {
        return video != null && video.belongsToShorts() && !video.isLive && !video.isContentBlocked() &&
                !isEmbedPlayer() && getPlayer() != null && !getPlayer().isInPIPMode() &&
                !getPlayer().isEngineBlocked() && getViewManager().isPlayerInForeground() && !getGeneralData().isChildModeEnabled();
    }

    private void scheduleWarmShort() {
        if (canWarmShort(getVideo()) && mBuntalWarmTarget == null && mBuntalWarmAttempts < 5)
            Utils.postDelayed(mBuntalWarmNext, 1500);
    }

    private void warmNextShort() {
        Video current = getVideo();
        if (!canWarmShort(current) || mBuntalWarmTarget != null) return;
        if (++mBuntalWarmAttempts > 5) return;
        if (!getPlayer().isPlaying() || getPlayer().isLoading()) { scheduleWarmShort(); return; }
        VideoGroup group = current.getGroup();
        Video next = group != null ? findAdjacentShort(group, current, true) : null;
        if (next == null || next.isLive || next.videoId == null) return;
        mBuntalWarmTarget = next;
        final String nextId = next.videoId;
        mBuntalWarmVideoId = nextId;
        final long request = mSafetyRequest;
        mBuntalWarmAction = verifiedFormat(next).subscribeOn(Schedulers.io())
                .timeout(12, TimeUnit.SECONDS).observeOn(AndroidSchedulers.mainThread())
                .subscribe(format -> {
                    if (request != mSafetyRequest || getVideo() != current || mBuntalWarmTarget != next ||
                            !canWarmShort(current) || !nextId.equals(next.videoId) || next.isContentBlocked() || format.isUnplayable() ||
                            ContentSafetyPolicy.isRisky(format.getDescription(), format.getPlayabilityReason())) return;
                    mBuntalWarmFormat = format;
                    mBuntalWarmTime = android.os.SystemClock.elapsedRealtime();
                    if (getPlayer().isPlaying() && !getPlayer().isLoading() && !format.isLive() &&
                            format.containsDashFormats() && acceptAdaptiveFormats(format) &&
                            !(getPlayerTweaksData().isHighBitrateFormatsEnabled() && format.hasExtendedHlsFormats())) {
                        FormatItem v = getPlayer().getVideoFormat(), a = getPlayer().getAudioFormat();
                        int size = v == null ? 720 : Math.min(v.getWidth(), v.getHeight());
                        mBuntalWarmBytes = BuntalShortsCache.warm(getContext(), format,
                                v == null ? null : v.getFormatId(), a == null ? null : a.getFormatId(), size > 0 ? size : 720);
                    }
                }, error -> { /* Original safety/load path remains the fallback. */ });
    }

    @Override
    public void onPlay() { scheduleWarmShort(); }

    @Override
    public void onPause() {
        cancelBuntalWarmWork();
        if (mBuntalWarmFormat == null) mBuntalWarmTarget = null;
    }

    @Override
    public void onBuffering() {
        // Do not let speculative network work compete with a buffering current video.
        cancelBuntalWarmWork();
        if (mBuntalWarmFormat == null) mBuntalWarmTarget = null;
    }
    private final Runnable mReloadVideo = () -> {
        getMainController().onNewVideo(getVideo());
    };
    private final Runnable mLoadNext = this::loadNext;
    private final Runnable mMetadataSync = () -> {
        if (getPlayer() != null) {
            waitMetadataSync(getVideo(), false);
        }
    };
    private final Runnable mRestartEngine = () -> {
        if (getPlayer() != null) {
            getPlayer().restartEngine(); // properly save position of the current track
        }
    };
    private final Runnable mOnApplyPlaybackMode = () -> {
        if (getPlayer() != null && getPlayer().getPositionMs() >= getPlayer().getDurationMs()) {
            applyPlaybackMode(getPlaybackMode());
        }
    };
    private final Runnable mShowProgressBar = () -> {
        if (getPlayer() != null) {
            getPlayer().showProgressBar(true);
        }
    };

    public VideoLoaderController() {
        mPlaylist = Playlist.instance();
    }

    @Override
    public void onInit() {
        mSuggestionsController = getController(SuggestionsController.class);
    }

    @Override
    public void onNewVideo(Video item) {
        cancelBuntalWarmWork();
        if (item == null || item != mBuntalWarmTarget) clearBuntalWarm();
        mBuntalWarmAttempts = 0;
        mShortContinuationVideo = null;
        mShortContinuationRequest++;
        if (item == null) {
            return;
        }

        item.isShuffled = false;

        if (!item.fromQueue && !item.belongsToPlaybackQueue()) {
            mPlaylist.add(item);
        } else {
            item.fromQueue = false;
        }

        if (getPlayer() != null && getPlayer().isEngineInitialized()) { // player is initialized
            // Fix improperly resized video after exit from PIP (Device Formuler Z8 Pro)
            loadVideo(item); // force play immediately even the same video
        } else {
            mPendingVideo = item;
        }
    }

    @Override
    public void onEngineInitialized() {
        if (getPlayer() == null) {
            return;
        }
        
        loadVideo(Helpers.firstNonNull(mPendingVideo, getVideo()));
        getPlayer().setButtonState(R.id.action_repeat, getPlayerData().getPlaybackMode());
        mPendingVideo = null;
    }

    @Override
    public void onEngineReleased() {
        clearBuntalWarm();
        mShortContinuationVideo = null;
        mShortContinuationRequest++;
        disposeActions();
    }

    @Override
    public void onVideoLoaded(Video video) {
        if (getPlayer() == null) {
            return;
        }
        
        getPlayer().setButtonState(R.id.action_repeat, video.finishOnEnded ? PlayerConstants.PLAYBACK_MODE_CLOSE : getPlayerData().getPlaybackMode());
        // Can't set title at this point
        //checkSleepTimer();
        scheduleWarmShort();
    }

    @Override
    public boolean onPreviousClicked() {
        loadPrevious();

        return true;
    }

    @Override
    public boolean onNextClicked() {
        if (getGeneralData().isChildModeEnabled()) {
            onPlayEnd();
        } else {
            loadNext();
        }

        return true;
    }

    /** Remote navigation in Shorts. Keep existing metadata/format safety checks on every jump. */
    public void skipBuntalShort(boolean forward) {
        moveBuntalShort(forward, false);
    }

    private boolean canAutoNextShort(Video video) {
        return video != null && !video.finishOnEnded && !video.isLive &&
                (video.belongsToShorts() || video.belongsToShortsGroup()) &&
                getPlayer() != null && !isEmbedPlayer() && !getPlayer().isInPIPMode() &&
                !getPlayer().isEngineBlocked() && getViewManager().isPlayerInForeground() &&
                !getGeneralData().isChildModeEnabled();
    }

    private boolean moveBuntalShort(boolean forward, boolean automatic) {
        Video current = getVideo();
        if (getPlayer() == null || current == null || getGeneralData().isChildModeEnabled() ||
                !(current.belongsToShorts() || current.belongsToShortsGroup())) return false;
        if (!forward) { mShortContinuationVideo = null; mShortContinuationRequest++; }
        VideoGroup group = current.getGroup();
        if (group == null || group.isEmpty()) return false;
        Video target = findAdjacentShort(group, current, forward);
        if (target != null) {
            mShortContinuationVideo = null;
            openVideoInt(target);
            return true;
        }
        if (!forward || group.getNextPageKey() == null || mSuggestionsController == null) return false;
        long now = android.os.SystemClock.elapsedRealtime();
        if (mShortContinuationVideo == current && now - mShortContinuationTime < 5000) return true;
        mShortContinuationVideo = current;
        mShortContinuationTime = now;
        final long request = ++mShortContinuationRequest;
        mSuggestionsController.continueBuntalShorts(group, () -> {
            if (mShortContinuationVideo != current || request != mShortContinuationRequest) return;
            mShortContinuationVideo = null;
            if (getPlayer() == null || getVideo() != current || (!automatic && getPlayer().isOverlayShown()) ||
                    getAppDialogPresenter().isDialogShown() || getGeneralData().isChildModeEnabled()) return;
            if (automatic && (!canAutoNextShort(current) || !getPlayer().getPlayWhenReady() ||
                    getPlayer().getPositionMs() + 1000 < getPlayer().getDurationMs())) return;
            Video next = findAdjacentShort(group, current, true);
            if (next != null) openVideoInt(next);
            else if (automatic) stopPlayback();
        });
        if (automatic) Utils.postDelayed(() -> {
            if (mShortContinuationVideo != current || request != mShortContinuationRequest) return;
            mShortContinuationVideo = null;
            mShortContinuationRequest++;
            if (canAutoNextShort(current) && getVideo() == current && getPlayer().getPlayWhenReady() &&
                    getPlayer().getPositionMs() + 1000 >= getPlayer().getDurationMs() &&
                    !getAppDialogPresenter().isDialogShown()) stopPlayback();
        }, 8000);
        return true;
    }

    private static Video findAdjacentShort(VideoGroup group, Video current, boolean forward) {
        int index = group.indexOf(current);
        if (index < 0) return null;
        int step = forward ? 1 : -1;
        for (int i = index + step; i >= 0 && i < group.getSize(); i += step) {
            Video candidate = group.get(i);
            if (candidate != null && !candidate.equals(current) && candidate.hasVideo() && !candidate.isUpcoming && !candidate.isLive &&
                    (candidate.isShorts || candidate.belongsToShorts()) && !candidate.isContentBlocked()) return candidate;
        }
        return null;
    }

    public void loadPrevious() {
        if (getPlayer() == null) {
            return;
        }

        openVideoInt(mSuggestionsController.getPrevious());

        if (getPlayerTweaksData().isPlayerUiOnNextEnabled()) {
            getPlayer().showOverlay(true);
        }
    }

    public void loadNext() {
        if (getPlayer() == null || getVideo() == null) {
            return;
        }

        Video next = mSuggestionsController.getNext();

        if (next != null) {
            openVideoInt(next);
        } else {
            waitMetadataSync(getVideo(), true);
        }

        if (getPlayerTweaksData().isPlayerUiOnNextEnabled()) {
            getPlayer().showOverlay(true);
        }
    }

    @Override
    public void onPlayEnd() {
        if (getPlayer() == null) {
            return;
        }

        // Stop the playback if the user is browsing options or reading comments
        int playbackMode = getPlaybackMode();
        if (getAppDialogPresenter().isDialogShown() && !getAppDialogPresenter().isOverlay() &&
                (canAutoNextShort(getVideo()) || playbackMode != PlayerConstants.PLAYBACK_MODE_ONE)) {
            getAppDialogPresenter().setOnFinish(mOnApplyPlaybackMode);
        } else {
            applyPlaybackMode(playbackMode);
        }
    }

    @Override
    public void onSuggestionItemClicked(Video item) {
        openVideoInt(item);

        if (getPlayer() != null)
            getPlayer().showControls(false);
    }

    @Override
    public boolean onKeyDown(int keyCode) {
        Utils.removeCallbacks(mRestartEngine);

        return false;
    }

    /**
     * Force load and play!
     */
    private void loadVideo(Video item) {
        if (getPlayer() != null && item != null) {
            if (item.isContentBlocked()) {
                disposeActions();
                rejectPlayback(getPlayer(), R.string.content_safety_blocked);
                return;
            }
            mPlaylist.setCurrent(item);
            getPlayer().setVideo(item);
            getPlayer().resetPlayerState();
            loadFormatInfo(item);
        }
    }

    /**
     * Force load suggestions.
     */
    private void loadSuggestions(Video item) {
        if (getPlayer() == null) {
            return;
        }

        if (item != null) {
            mPlaylist.setCurrent(item);
            getPlayer().setVideo(item);
            mSuggestionsController.loadSuggestions(item);
        }
    }

    private void waitMetadataSync(Video current, boolean showLoadingMsg) {
        if (current == null) {
            return;
        }

        if (current.nextMediaItem != null) {
            openVideoInt(Video.from(current.nextMediaItem));
        } else if (!current.isSynced) { // Maybe there's nothing left. E.g. when casting from phone
            // Wait in a loop while suggestions have been loaded...
            if (showLoadingMsg) {
                MessageHelpers.showMessage(getContext(), R.string.wait_data_loading);
            }
            // Short videos next fix (suggestions aren't loaded yet)
            boolean isEnded = getPlayer() != null && Math.abs(getPlayer().getDurationMs() - getPlayer().getPositionMs()) < 100;
            if (isEnded) {
                Utils.postDelayed(mMetadataSync, 1_000);
            }
        }
    }

    private void loadFormatInfo(Video video) {
        if (getPlayer() == null) {
            return;
        }

        disposeActions();
        if (video.videoId == null || video.videoId.trim().isEmpty()) {
            rejectPlayback(getPlayer(), R.string.content_safety_unverified);
            return;
        }
        Utils.post(mShowProgressBar);
        final long request = mSafetyRequest;
        final PlaybackView requestedPlayer = getPlayer();
        YouTubeServiceManager.instance().allowRestrictedVideos(false);
        MediaItemFormatInfo warm = mBuntalWarmTarget == video && video.videoId.equals(mBuntalWarmVideoId) && mBuntalWarmFormat != null &&
                android.os.SystemClock.elapsedRealtime() - mBuntalWarmTime < 45_000 ? mBuntalWarmFormat : null;
        clearBuntalWarm();
        mFormatInfoAction = (warm != null ? Single.just(warm) : verifiedFormat(video))
                .timeout(20, TimeUnit.SECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(formatInfo -> {
                    if (request != mSafetyRequest || getPlayer() != requestedPlayer ||
                            requestedPlayer.getVideo() != video) return;
                    if (formatInfo.isUnplayable() || video.isContentBlocked() ||
                            ContentSafetyPolicy.isRisky(formatInfo.getDescription(), formatInfo.getPlayabilityReason())) {
                        rejectPlayback(requestedPlayer, R.string.content_safety_blocked);
                        return;
                    }
                    processFormatInfo(video, formatInfo);
                }, error -> {
                    if (request != mSafetyRequest || getPlayer() != requestedPlayer ||
                            requestedPlayer.getVideo() != video) return;
                    rejectPlayback(requestedPlayer, error instanceof SafetyRejectedException ?
                            R.string.content_safety_blocked : R.string.content_safety_unverified);
                });
    }

    /** Metadata verification is shared by real playback and speculative requests. */
    private Single<MediaItemFormatInfo> verifiedFormat(Video video) {
        ServiceManager service = YouTubeServiceManager.instance();
        service.allowRestrictedVideos(false); // Always, regardless of Child Mode preference.
        MediaItemService mediaItemManager = service.getMediaItemService();

        // Request metadata even when the request contains only a video ID (cast/deep link).
        // A missing or failed metadata response must not fall back to unchecked playback.
        return mediaItemManager.getMetadataObserve(video.videoId)
                .firstOrError()
                .flatMap(metadata -> {
                    if (!video.videoId.equals(metadata.getVideoId()) || video.isContentBlocked() ||
                            !ContentSafetyPolicy.canPlay(metadata.getTitle(),
                            metadata.getDescription(), metadata.getAuthor(), metadata.getSecondTitle())) {
                        return Single.<MediaItemFormatInfo>error(new SafetyRejectedException());
                    }
                    service.allowRestrictedVideos(false);
                    return mediaItemManager.getFormatInfoObserve(video.videoId).firstOrError();
                });
    }

    private static final class SafetyRejectedException extends RuntimeException {}

    private void rejectPlayback(PlaybackView player, int message) {
        clearBuntalWarm();
        Utils.removeCallbacks(mShowProgressBar, mReloadVideo, mLoadNext, mRestartEngine, mMetadataSync);
        player.setPlayWhenReady(false);
        player.resetPlayerState();
        player.showProgressBar(false);
        player.clearSuggestions();
        player.showBackground(null);
        player.setTitle(getContext().getString(message));
        MessageHelpers.showMessage(getContext(), message);
        player.finishReally();
    }

    private void processFormatInfo(Video verifiedVideo, MediaItemFormatInfo formatInfo) {
        PlaybackView player = getPlayer();

        if (player == null || verifiedVideo == null) {
            return;
        }

        String bgImageUrl = null;

        verifiedVideo.sync(formatInfo);

        // Fix stretched video for a couple milliseconds (before the onVideoSizeChanged gets called)
        applyAspectRatio(formatInfo);

        if (formatInfo.getPaidContentText() != null && getSponsorBlockData().isPaidContentNotificationEnabled()) {
            MessageHelpers.showMessage(getContext(), formatInfo.getPaidContentText());
        }

        if (acceptAdaptiveFormats(formatInfo) && formatInfo.containsDashFormats()) {
            Log.d(TAG, "Loading regular video in dash format...");

            if (getPlayerTweaksData().isHighBitrateFormatsEnabled() && formatInfo.hasExtendedHlsFormats()) {
                player.openMerged(formatInfo, formatInfo.getHlsManifestUrl());
            } else {
                player.openDash(formatInfo);
            }
        } else if (acceptAdaptiveFormats(formatInfo) && formatInfo.containsSabrFormats()) {
            Log.d(TAG, "Loading video in sabr format...");
            player.openSabr(formatInfo);
        } else if (acceptDashLive(formatInfo)) {
            Log.d(TAG, "Loading live video (current or past live stream) in dash format...");
            player.openDashUrl(formatInfo.getDashManifestUrl());
        } else if (formatInfo.isLive() && formatInfo.containsHlsUrl()) {
            Log.d(TAG, "Loading live video (current or past live stream) in hls format...");
            player.openHlsUrl(formatInfo.getHlsManifestUrl());
        } else if (formatInfo.containsUrlFormats()) {
            Log.d(TAG, "Loading url list video. This is always LQ...");
            player.openUrlList(formatInfo.createUrlList());
        } else {
            Log.d(TAG, "Empty format info received. Seems future live translation. No video data to pass to the player.");
            player.setTitle(formatInfo.getPlayabilityReason());
            player.showProgressBar(false);
            mSuggestionsController.loadSuggestions(verifiedVideo);
            player.showOverlay(true);
            reloadVideo(30 * 1_000);
        }

        player.showBackground(bgImageUrl); // remove bg (if video playing) or set another bg
    }

    private void reloadVideo(int delayMs) {
        if (getPlayer() == null) {
            return;
        }

        if (getPlayer().isEngineInitialized()) {
            Log.d(TAG, "Reloading the video...");
            Utils.postDelayed(mReloadVideo, delayMs);
        }
    }

    private void loadNextVideo(int delayMs) {
        if (getPlayer() == null) {
            return;
        }

        if (getPlayer().isEngineInitialized()) {
            Log.d(TAG, "Starting the next video...");
            Utils.postDelayed(mLoadNext, delayMs);
        }
    }

    private void restartEngine(int delayMs) {
        if (getPlayer() != null) {
            Log.d(TAG, "Restarting the engine...");
            Utils.postDelayed(mRestartEngine, delayMs);
        }
    }

    private void openVideoInt(Video item) {
        if (item == null) {
            return;
        }

        disposeActions();

        if (item.hasVideo()) {
            // NOTE: Next clicked: instant playback even a mix
            // NOTE: Bypass PIP fullscreen on next caused by startView
            getMainController().onNewVideo(item);
            //getPlayer().showOverlay(true);
        } else {
            VideoActionPresenter.instance(getContext()).apply(item);
        }
    }

    private boolean isActionsRunning() {
        return RxHelper.isAnyActionRunning(mFormatInfoAction);
    }

    private void disposeActions() {
        mSafetyRequest++;
        Utils.removeCallbacks(mShowProgressBar);
        MediaServiceManager.instance().disposeActions();
        RxHelper.disposeActions(mFormatInfoAction);
        Utils.removeCallbacks(mReloadVideo, mLoadNext, mRestartEngine, mMetadataSync);
    }

    public void restartEngine() {
        restartEngine(1_000);
    }

    public void reloadVideo() {
        reloadVideo(1_000);
    }

    private void applyPlaybackMode(int playbackMode) {
        if (getPlayer() == null) {
            return;
        }

        Video video = getVideo();
        // Fix simultaneous videos loading (e.g. when playback ends and user opens new video)
        if (video == null || isActionsRunning()) {
            return;
        }

        if (canAutoNextShort(video)) {
            // Auto-next takes precedence over the legacy repeat-one Shorts default.
            // Never fall through to unrelated suggestions when no eligible Short remains.
            if (getPlayer().getPlayWhenReady() && !moveBuntalShort(true, true)) stopPlayback();
            return;
        }
        if (isEmbedPlayer()) {
            playbackMode = PlayerConstants.PLAYBACK_MODE_CLOSE;
        }

        switch (playbackMode) {
            case PlayerConstants.PLAYBACK_MODE_REVERSE_LIST:
                if (video.hasPlaylist() || video.belongsToChannelUploads() || video.belongsToChannel()) {
                    VideoGroup group = video.getGroup();
                    if (group != null && group.indexOf(video) != 0) { // stop after first
                        onPreviousClicked();
                    }
                    break;
                }
            case PlayerConstants.PLAYBACK_MODE_ALL:
            case PlayerConstants.PLAYBACK_MODE_SHUFFLE:
                loadNext();
                break;
            case PlayerConstants.PLAYBACK_MODE_ONE:
                if (VERSION.SDK_INT <= 19) {
                    // Fix frozen image on Android 4
                    restartEngine();
                } else {
                    getPlayer().setPositionMs(0);
                }
                break;
            case PlayerConstants.PLAYBACK_MODE_CLOSE:
                // Close player if suggestions not shown
                // Except when playing from queue
                if (mPlaylist.getNext() != null && !getPlayerTweaksData().isQueueRespectsPlaybackMode()) {
                    loadNext();
                } else {
                    AppDialogPresenter dialog = getAppDialogPresenter();
                    if (!getPlayer().isSuggestionsShown() && (!dialog.isDialogShown() || dialog.isOverlay())) {
                        dialog.closeDialog();
                        getPlayer().finishReally();
                    }
                }
                break;
            case PlayerConstants.PLAYBACK_MODE_PAUSE:
                // Stop player after each video.
                // Except when playing from queue
                if (mPlaylist.getNext() != null && !getPlayerTweaksData().isQueueRespectsPlaybackMode()) {
                    loadNext();
                } else {
                    stopPlayback();
                }
                break;
            case PlayerConstants.PLAYBACK_MODE_LIST:
                // if video has a playlist load next or restart playlist
                if (video.hasNextPlaylist() || mPlaylist.getNext() != null) {
                    loadNext();
                } else {
                    //restartPlaylistIfNeeded();
                    stopPlayback();
                }
                break;
            default:
                Log.e(TAG, "Undetected repeat mode " + playbackMode);
                break;
        }
    }

    private void stopPlayback() {
        if (getPlayer() == null) {
            return;
        }

        getPlayer().setPositionMs(getPlayer().getDurationMs());
        getPlayer().setPlayWhenReady(false);
        getPlayer().showSuggestions(true);
    }

    private void restartPlaylistIfNeeded() {
        if (getPlayer() == null || getVideo() == null) {
            return;
        }
        
        VideoGroup group = getVideo().getGroup(); // Get the VideoGroup (playlist)

        if (group != null && !group.isEmpty() && getVideo().belongsToSamePlaylistGroup()) {
            openVideoInt(group.get(0));
        } else {
            Log.e(TAG, "VideoGroup is null or empty. Can't restart playlist.");
            stopPlayback();
        }
    }

    private boolean acceptAdaptiveFormats(MediaItemFormatInfo formatInfo) {
        if (getPlayerData().isLegacyCodecsForced() && formatInfo.containsUrlFormats()) {
            return false;
        }

        if (getPlayerTweaksData().isHlsStreamsForced() && formatInfo.isLive() && formatInfo.containsHlsUrl()) {
            return false;
        }

        if (formatInfo.isLive() && getPlayerTweaksData().isDashUrlStreamsForced() && formatInfo.containsDashUrl()) {
            return false;
        }

        if (formatInfo.isLive() && getPlayerTweaksData().isHlsStreamsForced() && formatInfo.containsHlsUrl()) {
            return false;
        }

        return true;
    }

    private boolean preferSabrLive(MediaItemFormatInfo formatInfo) {
        return getMediaServiceData().isSabrLiveEnabled() && formatInfo.isLive() && formatInfo.containsSabrFormats();
    }

    private boolean acceptDashLive(MediaItemFormatInfo formatInfo) {
        if (getPlayerTweaksData().isHlsStreamsForced() && formatInfo.isLive() && formatInfo.containsHlsUrl()) {
            return false;
        }

        return formatInfo.isLive() && formatInfo.containsDashUrl();
    }

    @Override
    public void onMetadata(MediaItemMetadata metadata) {
        initRandomNext();
    }

    private void initRandomNext() {
        MediaServiceManager.instance().disposeActions();

        PlaybackView player = getPlayer();
        PlayerData playerData = getPlayerData();
        Video current = getVideo();

        if (player == null || playerData == null || current == null || current.playlistInfo == null ||
                playerData.getPlaybackMode() != PlayerConstants.PLAYBACK_MODE_SHUFFLE) {
            return;
        }

        // NOTE: Shuffle only user created playlists (size != -1)
        if (current.playlistInfo.getSize() > MIN_SHUFFLE_SIZE) {
            Video video = new Video();
            video.playlistId = current.playlistId;
            video.playlistIndex = Utils.getRandomIndex(current.playlistInfo.getCurrentIndex(), current.playlistInfo.getSize());
            MediaServiceManager.instance().loadMetadata(video, randomMetadata -> {
                if (randomMetadata.getNextVideo() == null) {
                    return;
                }

                current.nextMediaItem = SimpleMediaItem.from(randomMetadata);
                current.isShuffled = true;
                player.setNextTitle(Video.from(current.nextMediaItem));
            });
        }
        //else {
        //    VideoGroup topRow = player.getSuggestionsByIndex(0); // the playlist row
        //
        //    if (topRow != null && topRow.isChapters()) {
        //        topRow = player.getSuggestionsByIndex(1);
        //    }
        //
        //    if (topRow != null) {
        //        int currentIdx = topRow.indexOf(current);
        //        int randomIndex = Utils.getRandomIndex(currentIdx, topRow.getSize());
        //
        //        if (randomIndex != -1) {
        //            Video nextVideo = topRow.get(randomIndex);
        //            current.nextMediaItem = SimpleMediaItem.from(nextVideo);
        //            current.isShuffled = true;
        //            player.setNextTitle(nextVideo);
        //        }
        //    }
        //}
    }

    private int getPlaybackMode() {
        int playbackMode = getPlayerData().getPlaybackMode();

        Video video = getVideo();
        if (video != null && video.finishOnEnded) {
            playbackMode = PlayerConstants.PLAYBACK_MODE_CLOSE;
        } else if (video != null && video.belongsToShortsGroup() && getPlayerTweaksData().isLoopShortsEnabled()) {
            playbackMode = PlayerConstants.PLAYBACK_MODE_ONE;
        }
        return playbackMode;
    }

    /**
     * Fix stretched video for a couple milliseconds (before the onVideoSizeChanged gets called)
     */
    private void applyAspectRatio(MediaItemFormatInfo formatInfo) {
        if (getPlayer() == null) {
            return;
        }

        // Fix stretched video for a couple milliseconds (before the onVideoSizeChanged gets called)
        if (formatInfo.containsDashFormats()) {
            MediaFormat format = formatInfo.getAdaptiveFormats().get(0);
            int width = format.getWidth();
            int height = format.getHeight();
            boolean isShorts = width < height;
            if (width > 0 && height > 0 && (getPlayerData().getAspectRatio() == PlayerData.ASPECT_RATIO_DEFAULT || isShorts)) {
                getPlayer().setAspectRatio((float) width / height);
            } else {
                getPlayer().setAspectRatio(getPlayerData().getAspectRatio());
            }
        }
    }

    private void preloadNextVideoIfNeeded() {
        if (isEmbedPlayer() || getPlayer() == null || getVideo() == null || getVideo().isLive) {
            return;
        }

        if (getPlayer().getDurationMs() - getPlayer().getPositionMs() < 50_000) {
            MediaServiceManager.instance().loadFormatInfo(mSuggestionsController.getNext(), formatInfo -> {});
        }
    }
}
