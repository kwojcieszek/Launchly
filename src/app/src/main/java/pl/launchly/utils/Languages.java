package pl.launchly.utils;

import android.app.Activity;
import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

public final class Languages {
    private static final String STORE = "language";
    private Languages() {}

    public static String tag(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            LocaleList locales = context.getSystemService(LocaleManager.class).getApplicationLocales();
            return locales.isEmpty() ? "" : locales.get(0).getLanguage();
        }
        return context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString("tag", "");
    }

    public static Context wrap(Context base) {
        if (Build.VERSION.SDK_INT >= 33) return base;
        String tag = tag(base);
        if (tag.isEmpty()) return base;
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(tag));
        return base.createConfigurationContext(config);
    }

    public static void apply(Activity activity, String tag) {
        if (tag.equals(tag(activity))) return;
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tag));
        } else {
            activity.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit().putString("tag", tag).apply();
            activity.recreate();
        }
    }
}
