package pl.launchly.receivers;

import android.content.*;

public final class PackageChangeReceiver extends BroadcastReceiver {
    private final Runnable refresh;

    public PackageChangeReceiver(Runnable refresh) {
        this.refresh = refresh;
    }

    public static IntentFilter filter() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        return filter;
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_PACKAGE_REMOVED.equals(intent.getAction())
                && intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;
        refresh.run();
    }
}
