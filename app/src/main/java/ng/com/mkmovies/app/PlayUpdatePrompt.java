package ng.com.mkmovies.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;

import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;

/** Google Play owns consent and the download. A restart always requires a user action here. */
final class PlayUpdatePrompt {
    static final int REQUEST = 703;
    interface Ready { boolean canPrompt(); }

    private final Activity host;
    private final Ready ready;
    private final AppUpdateManager manager;
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable check = this::checkNow;
    private final InstallStateUpdatedListener listener = state -> onStatus(state.installStatus());
    private boolean resumed, checking, inFlow, downloaded, installing, later;
    private long nextCheck;
    private AlertDialog restart;

    PlayUpdatePrompt(Activity host, Ready ready) {
        this.host = host;
        this.ready = ready;
        manager = AppUpdateManagerFactory.create(host.getApplicationContext());
        prefs = host.getSharedPreferences("mk_play_updates", Activity.MODE_PRIVATE);
    }

    void resume() {
        if (resumed) return;
        resumed = true;
        manager.registerListener(listener);
        // Re-read the Play state: a flexible download may have finished in the background.
        nextCheck = 0;
        scheduleCheck();
    }

    void pause() {
        if (!resumed) return;
        resumed = false;
        main.removeCallbacks(check);
        manager.unregisterListener(listener);
    }

    void close() {
        pause();
        if (restart != null) restart.dismiss();
    }

    void scheduleCheck() {
        if (!resumed || inFlow || installing || checking) return;
        main.removeCallbacks(check);
        main.postDelayed(check, 1400);
    }

    private boolean canShow() {
        return resumed && host.hasWindowFocus() && !host.isFinishing() && !host.isDestroyed()
                && !inFlow && !installing && (restart == null || !restart.isShowing()) && ready.canPrompt();
    }

    private void checkNow() {
        if (!canShow() || checking) return;
        if (downloaded) { offerRestart(); return; }
        if (SystemClock.elapsedRealtime() < nextCheck) return;
        checking = true;
        manager.getAppUpdateInfo().addOnCompleteListener(task -> {
            checking = false;
            if (!resumed) return;
            if (!task.isSuccessful()) {
                // Offline, sideloaded, or no Play account. Never block the app.
                nextCheck = SystemClock.elapsedRealtime() + 60000;
                return;
            }
            AppUpdateInfo info = task.getResult();
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                downloaded = true;
                offerRestart();
                return;
            }
            if (!canShow()) return;
            nextCheck = SystemClock.elapsedRealtime() + 15 * 60000L;
            if (info.installStatus() == InstallStatus.DOWNLOADING ||
                    info.installStatus() == InstallStatus.PENDING ||
                    info.installStatus() == InstallStatus.INSTALLING ||
                    info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE ||
                    !info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) return;
            int code = info.availableVersionCode();
            long now = System.currentTimeMillis();
            if (!UpdatePolicy.offer(BuildConfig.VERSION_CODE, code, prefs.getInt("version", -1),
                    prefs.getLong("offered", 0L), now)) return;
            try {
                inFlow = manager.startUpdateFlowForResult(info, host,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(), REQUEST);
                if (inFlow) prefs.edit().putInt("version", code).putLong("offered", now).apply();
            } catch (IntentSender.SendIntentException ignored) {
                inFlow = false;
            }
        });
    }

    void result(int code) {
        inFlow = false;
        if (code == Activity.RESULT_OK) {
            nextCheck = 0;
            scheduleCheck();
        } else if (code != Activity.RESULT_CANCELED) {
            Toast.makeText(host, "Update unavailable. You can keep using MK Movies.", Toast.LENGTH_SHORT).show();
        }
    }

    private void onStatus(int status) {
        if (status == InstallStatus.DOWNLOADED) {
            downloaded = true;
            scheduleCheck();
        } else if (status == InstallStatus.CANCELED || status == InstallStatus.FAILED) {
            installing = false;
            downloaded = false;
        }
    }

    private void offerRestart() {
        if (!canShow() || later) return;
        restart = new AlertDialog.Builder(host)
                .setTitle("MK Movies update ready")
                .setMessage("Restart the app to finish installing the update, or keep watching and restart later.")
                .setNegativeButton("Later", (d, which) -> later = true)
                .setOnCancelListener(d -> later = true)
                .setPositiveButton("Restart now", (d, which) -> {
                    installing = true;
                    manager.completeUpdate().addOnFailureListener(error -> {
                        installing = false;
                        downloaded = false;
                        nextCheck = SystemClock.elapsedRealtime() + 60000;
                        if (resumed) Toast.makeText(host, "Could not restart. Try again from Google Play.",
                                Toast.LENGTH_LONG).show();
                    });
                }).show();
    }
}
