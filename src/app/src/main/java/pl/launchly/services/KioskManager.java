package pl.launchly.services;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.os.Build;
import android.util.Log;
import java.util.*;
import pl.launchly.models.Config;
import pl.launchly.receivers.AdminReceiver;
import pl.launchly.ui.launcher.LauncherActivity;

public final class KioskManager {
    public enum Command { NONE, ENTER, EXIT, PIN }

    private final DevicePolicyManager policy;
    private final Context context;
    private final ComponentName admin;
    private final SharedPreferences preferences;
    public Command pending = Command.NONE;

    public KioskManager(Context context) {
        this.context = context;
        admin = new ComponentName(context, AdminReceiver.class);
        policy = context.getSystemService(DevicePolicyManager.class);
        preferences = context.getSharedPreferences("device", Context.MODE_PRIVATE);
    }

    public boolean owner() {
        return policy != null && policy.isDeviceOwnerApp(context.getPackageName());
    }

    public int state() {
        return context.getSystemService(ActivityManager.class).getLockTaskModeState();
    }

    public boolean enabled() {
        return preferences.getBoolean("managed", false) && owner();
    }

    public void sync(Config config) {
        Set<String> allowed = config.kioskPackages(context.getPackageName());
        policy.setLockTaskPackages(admin, allowed.toArray(new String[0]));
        int features = DevicePolicyManager.LOCK_TASK_FEATURE_HOME;
        if (Build.VERSION.SDK_INT >= 30) features |= DevicePolicyManager.LOCK_TASK_FEATURE_BLOCK_ACTIVITY_START_IN_TASK;
        policy.setLockTaskFeatures(admin, features);
    }

    public boolean apply(Activity home, Config config) {
        Command command = pending;
        pending = Command.NONE;
        try {
            if (command == Command.EXIT) {
                if (state() != ActivityManager.LOCK_TASK_MODE_NONE) home.stopLockTask();
                if (owner() && enabled()) clear();
            } else if (command == Command.PIN && !owner()) {
                home.startLockTask();
            } else if ((command == Command.ENTER && owner()) || enabled()) {
                if (command == Command.ENTER) {
                    preferences.edit().putBoolean("managed", true).apply();
                    IntentFilter filter = new IntentFilter(Intent.ACTION_MAIN);
                    filter.addCategory(Intent.CATEGORY_HOME);
                    filter.addCategory(Intent.CATEGORY_DEFAULT);
                    policy.addPersistentPreferredActivity(admin, filter,
                            new ComponentName(context, LauncherActivity.class));
                }
                sync(config);
                if (!policy.isLockTaskPermitted(context.getPackageName())) throw new SecurityException();
                if (state() == ActivityManager.LOCK_TASK_MODE_NONE) home.startLockTask();
            }
            if (command != Command.NONE) Log.i("Launchly", "Lock task request " + command);
            return true;
        } catch (RuntimeException e) {
            Log.e("Launchly", "Lock task failed", e);
            if (command == Command.ENTER) {
                try { clear(); } catch (RuntimeException failure) { Log.e("Launchly", "Policy cleanup", failure); }
            }
            return false;
        }
    }

    private void clear() {
        policy.clearPackagePersistentPreferredActivities(admin, context.getPackageName());
        policy.setLockTaskPackages(admin, new String[0]);
        policy.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_NONE);
        preferences.edit().remove("managed").apply();
    }
}
