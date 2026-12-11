package tv.bootlaunch.lite;

import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootLaunchLite";
    private static final String ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action) && !ACTION_QUICKBOOT.equals(action)) {
            return;
        }

        if (!Prefs.isEnabled(context)) {
            return;
        }

        final String targetPackage = Prefs.getTargetPackage(context);
        if (targetPackage.isEmpty()) {
            return;
        }

        int delaySeconds = Prefs.getDelaySeconds(context);
        if (delaySeconds <= 0) {
            launchPackage(context, targetPackage);
            return;
        }

        final Context appContext = context.getApplicationContext();
        final PendingResult pendingResult = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    launchPackage(appContext, targetPackage);
                } finally {
                    pendingResult.finish();
                }
            }
        }, delaySeconds * 1000L);
    }

    static boolean launchPackage(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return false;
        }

        PackageManager pm = context.getPackageManager();
        Intent launchIntent = pm.getLeanbackLaunchIntentForPackage(packageName);
        if (launchIntent == null) {
            launchIntent = pm.getLaunchIntentForPackage(packageName);
        }
        if (launchIntent == null) {
            Log.w(TAG, "No launch intent found for " + packageName);
            return false;
        }

        launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        );

        try {
            context.startActivity(launchIntent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            Log.e(TAG, "Failed to launch " + packageName, e);
            return false;
        }
    }
}
