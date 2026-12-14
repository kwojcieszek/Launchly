package pl.launchly.receivers;

import android.content.*;
import android.provider.Settings;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        // A HOME activity may have already resumed before the broadcast arrives.
        int boot = Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        SharedPreferences store = context.getSharedPreferences("device", Context.MODE_PRIVATE);
        if (boot < 0 || store.getInt("lastHome", -2) != boot) {
            store.edit().putBoolean("pendingBoot", true).apply();
        }
        Log.i("Launchly", "Boot event received");
    }

    public static boolean consume(Context context) {
        SharedPreferences store = context.getSharedPreferences("device", Context.MODE_PRIVATE);
        int boot = Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        int previous = store.getInt("lastHome", boot);
        boolean pending = store.getBoolean("pendingBoot", false);
        store.edit().putInt("lastHome", boot).remove("pendingBoot").apply();
        return pending || (boot >= 0 && previous != boot);
    }
}
