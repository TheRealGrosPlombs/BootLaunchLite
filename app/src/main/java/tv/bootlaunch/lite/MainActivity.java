package tv.bootlaunch.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int[] DELAY_OPTIONS = {0, 2, 4, 6, 10};

    private Switch enableSwitch;
    private Button selectAppButton;
    private Button delayButton;
    private Button permissionButton;
    private Button testLaunchButton;
    private TextView selectedAppSummary;
    private TextView permissionHint;

    private static final class AppEntry {
        final String label;
        final String packageName;

        AppEntry(String label, String packageName) {
            this.label = label;
            this.packageName = packageName;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0F1318"));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(28);
        root.setPadding(pad, pad, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                dp(620),
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        column.setLayoutParams(colParams);

        TextView title = new TextView(this);
        title.setText("BootLaunch Lite");
        title.setTextColor(Color.parseColor("#F8FAFC"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        column.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Launches your selected app after boot with zero background services.");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subParams.topMargin = dp(6);
        subParams.bottomMargin = dp(20);
        column.addView(subtitle, subParams);

        enableSwitch = new Switch(this);
        enableSwitch.setText("Enable launch on boot");
        enableSwitch.setTextColor(Color.parseColor("#F1F5F9"));
        enableSwitch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        enableSwitch.setPadding(dp(16), dp(14), dp(16), dp(14));
        enableSwitch.setBackground(createFocusableBackground("#18202A", "#253244"));
        enableSwitch.setFocusable(true);
        enableSwitch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setEnabled(MainActivity.this, enableSwitch.isChecked());
                refreshUi();
            }
        });
        column.addView(enableSwitch, rowParams(0, 12));

        selectAppButton = createActionButton();
        selectAppButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAppPicker();
            }
        });
        column.addView(selectAppButton, rowParams(0, 6));

        selectedAppSummary = new TextView(this);
        selectedAppSummary.setTextColor(Color.parseColor("#94A3B8"));
        selectedAppSummary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        column.addView(selectedAppSummary, rowParams(dp(4), 14));

        delayButton = createActionButton();
        delayButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cycleDelay();
            }
        });
        column.addView(delayButton, rowParams(0, 12));

        permissionButton = createActionButton();
        permissionButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestOverlayPermission();
            }
        });
        column.addView(permissionButton, rowParams(0, 6));

        permissionHint = new TextView(this);
        permissionHint.setTextColor(Color.parseColor("#94A3B8"));
        permissionHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        column.addView(permissionHint, rowParams(dp(4), 16));

        testLaunchButton = createActionButton();
        testLaunchButton.setText("Test launch selected app");
        testLaunchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String pkg = Prefs.getTargetPackage(MainActivity.this);
                if (pkg.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Select an app first.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!BootReceiver.launchPackage(MainActivity.this, pkg)) {
                    Toast.makeText(MainActivity.this, "Could not launch " + pkg, Toast.LENGTH_SHORT).show();
                }
            }
        });
        column.addView(testLaunchButton, rowParams(0, 0));

        root.addView(column);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUi();
    }

    private void refreshUi() {
        boolean enabled = Prefs.isEnabled(this);
        enableSwitch.setChecked(enabled);

        String pkg = Prefs.getTargetPackage(this);
        if (pkg.isEmpty()) {
            selectAppButton.setText("Choose app to launch");
            selectedAppSummary.setText("No target app selected yet.");
        } else {
            String label = resolveAppLabel(pkg);
            selectAppButton.setText("Target app: " + label);
            selectedAppSummary.setText("Package: " + pkg);
        }

        int delay = Prefs.getDelaySeconds(this);
        delayButton.setText("Boot delay: " + (delay == 0 ? "Immediate (0s)" : delay + " seconds"));

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            permissionButton.setText("Background launch permission: Granted");
            permissionHint.setText("Android 11 boot launch is permitted.");
        } else {
            permissionButton.setText("Grant background launch permission (Required on Android 11)");
            permissionHint.setText("If Settings hides this screen on your TV box, run via ADB:\n"
                    + "adb shell appops set " + getPackageName() + " SYSTEM_ALERT_WINDOW allow");
        }

        boolean canTest = enabled && !pkg.isEmpty();
        testLaunchButton.setEnabled(canTest);
        testLaunchButton.setAlpha(canTest ? 1.0f : 0.45f);
    }

    private void cycleDelay() {
        int current = Prefs.getDelaySeconds(this);
        int next = DELAY_OPTIONS[0];
        for (int i = 0; i < DELAY_OPTIONS.length; i++) {
            if (DELAY_OPTIONS[i] == current) {
                next = DELAY_OPTIONS[(i + 1) % DELAY_OPTIONS.length];
                break;
            }
        }
        Prefs.setDelaySeconds(this, next);
        refreshUi();
    }

    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return;
        }
        Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
        );
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Settings screen unavailable. Grant via ADB appops.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void showAppPicker() {
        final List<AppEntry> apps = loadLaunchableApps();
        if (apps.isEmpty()) {
            Toast.makeText(this, "No launchable apps found.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).label + "  (" + apps.get(i).packageName + ")";
        }

        new AlertDialog.Builder(this)
                .setTitle("Select app to launch on boot")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Prefs.setTargetPackage(MainActivity.this, apps.get(which).packageName);
                        refreshUi();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private List<AppEntry> loadLaunchableApps() {
        PackageManager pm = getPackageManager();
        Map<String, AppEntry> byPackage = new HashMap<>();
        String selfPackage = getPackageName();

        String[] categories = {
                Intent.CATEGORY_LEANBACK_LAUNCHER,
                Intent.CATEGORY_LAUNCHER
        };

        for (String category : categories) {
            Intent queryIntent = new Intent(Intent.ACTION_MAIN);
            queryIntent.addCategory(category);
            List<ResolveInfo> results = pm.queryIntentActivities(queryIntent, 0);
            for (ResolveInfo info : results) {
                if (info.activityInfo == null) {
                    continue;
                }
                String pkg = info.activityInfo.packageName;
                if (selfPackage.equals(pkg) || byPackage.containsKey(pkg)) {
                    continue;
                }
                CharSequence rawLabel = info.loadLabel(pm);
                String label = rawLabel != null ? rawLabel.toString().trim() : pkg;
                if (label.isEmpty()) {
                    label = pkg;
                }
                byPackage.put(pkg, new AppEntry(label, pkg));
            }
        }

        List<AppEntry> list = new ArrayList<>(byPackage.values());
        Collections.sort(list, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return list;
    }

    private String resolveAppLabel(String packageName) {
        PackageManager pm = getPackageManager();
        try {
            CharSequence label = pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0));
            if (label != null && label.length() > 0) {
                return label.toString();
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return packageName;
    }

    private Button createActionButton() {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setTextColor(Color.parseColor("#F8FAFC"));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        button.setPadding(dp(18), dp(14), dp(18), dp(14));
        button.setBackground(createFocusableBackground("#18202A", "#0EA5E9"));
        button.setFocusable(true);
        return button;
    }

    private StateListDrawable createFocusableBackground(String normalHex, String focusedHex) {
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor(normalHex));
        normal.setCornerRadius(dp(8));
        normal.setStroke(dp(1), Color.parseColor("#2A3544"));

        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.parseColor("#223042"));
        focused.setCornerRadius(dp(8));
        focused.setStroke(dp(2), Color.parseColor(focusedHex));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, focused);
        states.addState(new int[]{}, normal);
        return states;
    }

    private LinearLayout.LayoutParams rowParams(int topDp, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = topDp;
        lp.bottomMargin = bottomDp;
        return lp;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        ));
    }
}
