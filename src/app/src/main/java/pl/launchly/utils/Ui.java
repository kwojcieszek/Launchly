package pl.launchly.utils;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import pl.launchly.*;
import pl.launchly.models.Config;

public final class Ui {
    private Ui() {}

    public static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    public static boolean dark(Context context, Config c) {
        int mode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return c.theme.equals("dark") || (c.theme.equals("system") && mode == Configuration.UI_MODE_NIGHT_YES);
    }

    public static int background(boolean dark, Config c) {
        if (!c.background.isEmpty()) return Color.parseColor(c.background);
        if (c.senior()) return dark ? 0xFF0F1C2F : 0xFFEDF3FA;
        return dark ? 0xFF101D1C : 0xFFF1F5F4;
    }

    public static int foreground(boolean dark, Config c) {
        if (!c.foreground.isEmpty()) return Color.parseColor(c.foreground);
        if (c.senior()) return dark ? 0xFFF5FAFF : 0xFF132947;
        return dark ? 0xFFF0FBF7 : 0xFF102D2A;
    }

    public static int card(boolean dark) { return dark ? 0xFF1E302F : Color.WHITE; }
    public static int accent(boolean dark) { return dark ? 0xFF69E6BE : 0xFF087960; }

    public static void round(View v, int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(v.getContext(), radius));
        shape.setColor(color);
        v.setBackground(shape);
        v.setClipToOutline(true);
    }

    public static void insets(Activity activity) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        View root = activity.findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void bars(Activity activity, boolean status, int bg) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                activity.getWindow(), activity.getWindow().getDecorView());
        boolean light = ColorUtils.calculateLuminance(bg) > 0.45;
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
        if (status) controller.show(WindowInsetsCompat.Type.statusBars());
        else controller.hide(WindowInsetsCompat.Type.statusBars());
    }

    public static void image(Launchly app, ImageView view, String key, boolean logo) {
        if (key.equals(view.getTag())) return;
        view.setTag(key);
        view.setImageResource(logo ? R.drawable.logo : 0);
        if (key.isEmpty()) return;
        app.io.execute(() -> {
            Bitmap bitmap = app.config.images.load(key, logo);
            app.getMainExecutor().execute(() -> {
                if (bitmap != null && key.equals(view.getTag())) view.setImageBitmap(bitmap);
            });
        });
    }

    public static void size(View view, int dp) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        params.height = params.width = dp(view.getContext(), dp);
        view.setLayoutParams(params);
    }
}
