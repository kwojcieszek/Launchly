package pl.launchly.repositories;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Telephony;
import android.telecom.TelecomManager;
import android.util.Log;
import java.util.*;
import pl.launchly.models.HomeTemplate.Shortcut;

final class ShortcutResolver {
    private final Context context;
    private final Set<String> installed;
    private final Map<Shortcut, String> found = new EnumMap<>(Shortcut.class);

    ShortcutResolver(Context context, Set<String> installed) {
        this.context = context;
        this.installed = installed;
    }

    Map<Shortcut, String> resolve() {
        try {
            TelecomManager calls = context.getSystemService(TelecomManager.class);
            if (calls != null) add(Shortcut.PHONE, calls.getDefaultDialerPackage());
            add(Shortcut.SMS, Telephony.Sms.getDefaultSmsPackage(context));
        } catch (RuntimeException e) {
            Log.w("Launchly", "Phone defaults unavailable", e);
        }
        resolve(Shortcut.PHONE, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:")),
                "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer");
        resolve(Shortcut.SMS, new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                "com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging");
        resolve(Shortcut.CONTACTS, main(Intent.CATEGORY_APP_CONTACTS),
                "com.google.android.contacts", "com.android.contacts", "com.samsung.android.app.contacts");
        resolve(Shortcut.CAMERA, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                "com.android.camera2", "com.google.android.GoogleCamera", "com.sec.android.app.camera");
        resolve(Shortcut.PHOTOS, main(Intent.CATEGORY_APP_GALLERY),
                "com.google.android.apps.photos", "com.android.gallery3d", "com.sec.android.gallery3d");
        resolve(Shortcut.CALENDAR, main(Intent.CATEGORY_APP_CALENDAR),
                "com.google.android.calendar", "com.android.calendar", "com.samsung.android.calendar");
        return Collections.unmodifiableMap(found);
    }

    private static Intent main(String category) {
        return new Intent(Intent.ACTION_MAIN).addCategory(category);
    }

    private boolean add(Shortcut role, String id) {
        if (id == null || !installed.contains(id) || found.containsValue(id)) return false;
        found.put(role, id);
        return true;
    }

    private void resolve(Shortcut role, Intent intent, String... known) {
        if (found.containsKey(role)) return;
        try {
            PackageManager packages = context.getPackageManager();
            ResolveInfo preferred = packages.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (preferred != null && preferred.activityInfo != null
                    && add(role, preferred.activityInfo.packageName)) return;
            for (String id : known) if (add(role, id)) return;
            for (ResolveInfo info : packages.queryIntentActivities(intent, PackageManager.MATCH_SYSTEM_ONLY)) {
                if (info.activityInfo != null && add(role, info.activityInfo.packageName)) return;
            }
        } catch (RuntimeException e) {
            Log.w("Launchly", "Shortcut unavailable: " + role, e);
        }
    }
}
