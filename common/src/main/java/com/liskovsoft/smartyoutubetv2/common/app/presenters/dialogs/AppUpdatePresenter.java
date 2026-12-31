package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs;

import android.annotation.SuppressLint;
import android.content.Context;
import com.liskovsoft.appupdatechecker2.AppUpdateChecker;
import com.liskovsoft.appupdatechecker2.AppUpdateCheckerListener;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.base.BasePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.utils.LoadingManager;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.util.ArrayList;
import java.util.List;

public class AppUpdatePresenter extends BasePresenter<Void> implements AppUpdateCheckerListener {
    @SuppressLint("StaticFieldLeak")
    private static AppUpdatePresenter sInstance;
    private final AppUpdateChecker mUpdateChecker;
    private final AppDialogPresenter mSettingsPresenter;
    private final String[] mUpdateManifestUrls;
    private boolean mIsForceCheck;

    public AppUpdatePresenter(Context context) {
        super(context);
        mUpdateChecker = new AppUpdateChecker(context, this);
        mSettingsPresenter = AppDialogPresenter.instance(context);
        mUpdateManifestUrls = context.getResources().getStringArray(R.array.update_urls);
    }

    public static AppUpdatePresenter instance(Context context) {
        if (sInstance == null) {
            sInstance = new AppUpdatePresenter(context);
        }

        sInstance.setContext(context);

        return sInstance;
    }

    public static void unhold() {
        sInstance = null;
    }

    public void start(boolean forceCheck) {
        if ("org.deotv.stable".equals(getContext().getPackageName())) {
            checkDeoUpdate(forceCheck);
            onFinish();
            return;
        }
        mIsForceCheck = forceCheck;

        if (forceCheck) {
            LoadingManager.showLoading(getContext(), true);
            mUpdateChecker.forceCheckForUpdates(mUpdateManifestUrls);
        } else {
            mUpdateChecker.checkForUpdates(mUpdateManifestUrls);
        }
    }

    // The existing startup/manual entry points both use the independent Deo channel.
    private static final java.util.concurrent.ExecutorService DEO_IO = java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.concurrent.atomic.AtomicBoolean DEO_BUSY = new java.util.concurrent.atomic.AtomicBoolean();
    private static long sLastDeoCheck;
    private DeoUpdateClient.Release mDeoRelease;

    private void checkDeoUpdate(boolean force) {
        Context context = getContext();
        if (context == null || (!force && !mUpdateChecker.isUpdateCheckEnabled())) return;
        long now = android.os.SystemClock.elapsedRealtime();
        if (!force && sLastDeoCheck != 0 && now - sLastDeoCheck < 6 * 60 * 60 * 1000L) return;
        if (!DEO_BUSY.compareAndSet(false,true)) {
            if (force) MessageHelpers.showMessage(context, "Deo TV: update task already running");
            return;
        }
        Context app = context.getApplicationContext();
        if (force) MessageHelpers.showMessage(context, "Deo TV: checking for updates...");
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        DEO_IO.execute(() -> {
            try {
                DeoUpdateClient.Release release = DeoUpdateClient.check();
                boolean newer = release.code > DeoUpdateClient.installedCode(app);
                main.post(() -> {
                    DEO_BUSY.set(false);
                    sLastDeoCheck = android.os.SystemClock.elapsedRealtime();
                    Context current = getContext();
                    if (current == null) return;
                    if (!newer) {
                        if (force) MessageHelpers.showMessage(current, R.string.update_not_found);
                        return;
                    }
                    mDeoRelease = release;
                    List<String> changes = new ArrayList<>();
                    for (String line : release.notes.split("\\n")) {
                        if (!line.trim().isEmpty() && changes.size() < 30) changes.add(line);
                    }
                    if (changes.isEmpty()) changes.add("Deo TV " + release.name);
                    if (force || GeneralData.instance(current).isOldUpdateNotificationsEnabled()) {
                        showUpdateDialog(release.name, changes, release.url);
                    } else {
                        pinUpdateSection(release.name, changes, release.url);
                    }
                });
            } catch (Exception error) {
                main.post(() -> {
                    DEO_BUSY.set(false);
                    if (force && getContext()!=null) MessageHelpers.showMessage(getContext(), "Deo TV: update check failed. Try again later.");
                });
            }
        });
    }

    private void installSelected(List<String> changelog, String apkPath) {
        Context context = getContext();
        if (context == null) return;
        if (!"org.deotv.stable".equals(context.getPackageName())) {
            GeneralData.instance(context).setChangelog(changelog);
            mUpdateChecker.installUpdate();
            return;
        }
        DeoUpdateClient.Release release = mDeoRelease;
        if (release == null || !release.url.equals(apkPath)) {
            MessageHelpers.showMessage(context, "Deo TV: check for updates again"); return;
        }
        if (!DEO_BUSY.compareAndSet(false,true)) {
            MessageHelpers.showMessage(context, "Deo TV: update task already running"); return;
        }
        Context app = context.getApplicationContext();
        MessageHelpers.showMessage(context, "Deo TV: downloading and verifying update...");
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        DEO_IO.execute(() -> {
            try {
                java.io.File apk = DeoUpdateClient.download(app, release);
                main.post(() -> {
                    DEO_BUSY.set(false);
                    Context current = getContext();
                    if (current == null || !Utils.isAppInForegroundFixed() || getViewManager().isPlayerInForeground()) return;
                    try {
                        DeoUpdateClient.install(current, apk);
                    } catch (Exception e) {
                        MessageHelpers.showMessage(current, "Deo TV: Android installer unavailable or installation not permitted");
                    }
                });
            } catch (Exception e) {
                main.post(() -> {
                    DEO_BUSY.set(false);
                    if (getContext()!=null) MessageHelpers.showMessage(getContext(), "Deo TV: download or verification failed. No APK installed.");
                });
            }
        });
    }

    @Override
    public void onUpdateFound(String versionName, List<String> changelog, String apkPath) {
        if (mIsForceCheck) {
            LoadingManager.showLoading(getContext(), false);
            showUpdateDialog(versionName, changelog, apkPath);
        } else if (GeneralData.instance(getContext()).isOldUpdateNotificationsEnabled()) {
            showUpdateDialog(versionName, changelog, apkPath);
        } else {
            pinUpdateSection(versionName, changelog, apkPath);
        }
    }

    @Override
    public void onUpdateError(Exception error) {
        if (mIsForceCheck) {
            LoadingManager.showLoading(getContext(), false);

            if (AppUpdateCheckerListener.LATEST_VERSION.equals(error.getMessage())) {
                MessageHelpers.showMessage(getContext(), R.string.update_not_found);
            } else {
                MessageHelpers.showMessage(getContext(), String.format("%s: %s", getContext().getString(R.string.update_error),
                        error.getCause() != null ? error.getCause().getMessage() : error.getMessage()));
            }
        }

        onFinish();
    }

    private void showUpdateDialog(String versionName, List<String> changelog, String apkPath) {
        // Don't show update dialog if the player opened or the app is collapsed
        if (getContext() == null || getViewManager().isPlayerInForeground() || !Utils.isAppInForegroundFixed()) {
            return;
        }

        mSettingsPresenter.appendSingleButton(
                UiOptionItem.from(getContext().getString(R.string.install_update), optionItem -> {
                    installSelected(changelog, apkPath);
                }, false));
        mSettingsPresenter.appendStringsCategory(getContext().getString(R.string.update_changelog), createChangelogOptions(changelog));
        //mSettingsPresenter.appendSingleSwitch(UiOptionItem.from(getContext().getString(R.string.show_again), optionItem -> {
        //    mUpdateChecker.enableUpdateCheck(optionItem.isSelected());
        //}, mUpdateChecker.isUpdateCheckEnabled()));

        //mSettingsPresenter.setOnFinish(getOnFinish());
        mSettingsPresenter.showDialog(String.format("%s %s", getContext().getString(R.string.app_name), versionName), AppUpdatePresenter::unhold);
    }

    private void pinUpdateSection(String versionName, List<String> changelog, String apkPath) {
        // Don't show update dialog if the player opened or the app is collapsed
        if (getContext() == null) {
            return;
        }

        BrowsePresenter.instance(getContext()).pinItem(getContext().getString(R.string.update_found), R.drawable.action_info, new ErrorFragmentData() {
            @Override
            public void onAction() {
                installSelected(changelog, apkPath);
            }

            @Override
            public String getMessage() {
                return String.format("%s %s", getContext().getString(R.string.app_name), versionName) + " " +
                        getContext().getString(R.string.update_changelog) + ":\n" +
                        createChangelog(changelog);
            }

            @Override
            public String getActionText() {
                return getContext().getString(R.string.install_update);
            }
        });
    }

    private List<OptionItem> createChangelogOptions(List<String> changelog) {
        List<OptionItem> options = new ArrayList<>();

        for (String change : changelog) {
            options.add(UiOptionItem.from(change));
        }

        return options;
    }

    private String createChangelog(List<String> changelog) {
        StringBuilder builder = new StringBuilder();

        int maxLines = 30;
        int lineNum = 0;

        for (String change : changelog) {
            if (lineNum > maxLines) {
                break;
            }

            builder.append("- ");
            builder.append(change);
            builder.append("\n");

            lineNum++;
        }

        return builder.toString();
    }
}
