package tv.bootlaunch.lite;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    private static final String PREF_NAME = "boot_launch_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TARGET_PACKAGE = "target_package";
    private static final String KEY_DELAY_SECONDS = "delay_seconds";

    private Prefs() {}

    private static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    static boolean isEnabled(Context context) {
        return get(context).getBoolean(KEY_ENABLED, true);
    }

    static void setEnabled(Context context, boolean enabled) {
        get(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    static String getTargetPackage(Context context) {
        return get(context).getString(KEY_TARGET_PACKAGE, "");
    }

    static void setTargetPackage(Context context, String packageName) {
        get(context).edit().putString(KEY_TARGET_PACKAGE, packageName == null ? "" : packageName).apply();
    }

    static int getDelaySeconds(Context context) {
        return get(context).getInt(KEY_DELAY_SECONDS, 2);
    }

    static void setDelaySeconds(Context context, int seconds) {
        get(context).edit().putInt(KEY_DELAY_SECONDS, Math.max(0, seconds)).apply();
    }
}
