package pl.launchly.repositories;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;
import java.text.Collator;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import pl.launchly.R;
import pl.launchly.models.InstalledApp;
import pl.launchly.models.HomeTemplate.Shortcut;

public final class ApplicationRepository {
    private final Context context;
    private final PackageManager packages;
    private final Executor icons = Executors.newSingleThreadExecutor();
    private final LruCache<String, Bitmap> cache = new LruCache<>(6 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };
    public Map<String, InstalledApp> installed = Collections.emptyMap();
    public Map<Shortcut, String> shortcuts = Collections.emptyMap();
    private volatile int generation;

    public Map<Shortcut, String> shortcutsFor(Set<String> ids) {
        return new ShortcutResolver(context, ids).resolve();
    }

    public Shortcut role(String id) {
        for (Map.Entry<Shortcut, String> entry : shortcuts.entrySet()) {
            if (id.equals(entry.getValue())) return entry.getKey();
        }
        return null;
    }

    public ApplicationRepository(Context context) {
        this.context = context;
        packages = context.getPackageManager();
    }

    public Map<String, InstalledApp> scan() {
        Map<String, InstalledApp> result = new LinkedHashMap<>();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : packages.queryIntentActivities(query, 0)) {
            ActivityInfo activity = info.activityInfo;
            String id = activity.packageName;
            if (!activity.exported || context.getPackageName().equals(id) || result.containsKey(id)) continue;
            try {
                PackageInfo pkg = packages.getPackageInfo(id, 0);
                String version = pkg.versionName == null ? Long.toString(pkg.getLongVersionCode()) : pkg.versionName;
                result.put(id, new InstalledApp(id, activity.applicationInfo.loadLabel(packages).toString(),
                        version, new ComponentName(id, activity.name)));
            } catch (PackageManager.NameNotFoundException | RuntimeException e) {
                Log.w("Launchly", "Package unavailable: " + id, e);
            }
        }
        Collator collator = Collator.getInstance();
        List<InstalledApp> sorted = new ArrayList<>(result.values());
        sorted.sort((a, b) -> collator.compare(a.name, b.name));
        result.clear();
        for (InstalledApp app : sorted) result.put(app.id, app);
        return result;
    }

    public void clearIcons() {
        generation++;
        cache.evictAll();
    }

    public void bind(ImageView view, InstalledApp app) {
        String key = generation + ":" + app.id;
        view.setTag(key);
        Bitmap found = cache.get(key);
        if (found != null) {
            view.setImageBitmap(found);
            return;
        }
        view.setImageResource(R.drawable.ic_grid);
        if (app.component == null) return;
        icons.execute(() -> {
            try {
                if (!key.equals(generation + ":" + app.id)) return;
                Drawable icon = packages.getActivityIcon(app.component);
                int size = Math.min(288, Math.round(112 * context.getResources().getDisplayMetrics().density));
                Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                icon.setBounds(0, 0, size, size);
                icon.draw(new Canvas(bitmap));
                cache.put(key, bitmap);
                context.getMainExecutor().execute(() -> {
                    if (key.equals(view.getTag())) view.setImageBitmap(bitmap);
                });
            } catch (PackageManager.NameNotFoundException | RuntimeException e) {
                Log.w("Launchly", "Icon unavailable", e);
            }
        });
    }
}
