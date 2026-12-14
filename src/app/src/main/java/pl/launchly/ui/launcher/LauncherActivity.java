package pl.launchly.ui.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.splashscreen.SplashScreen;
import androidx.recyclerview.widget.RecyclerView;
import pl.launchly.*;
import pl.launchly.models.Config;
import pl.launchly.receivers.BootReceiver;
import pl.launchly.ui.adapters.GridAdapter;
import pl.launchly.ui.settings.SettingsActivity;
import pl.launchly.utils.Languages;
import pl.launchly.utils.Ui;

public final class LauncherActivity extends ComponentActivity {
    private Launchly app;
    private RecyclerView grid;
    private GridAdapter adapter, favorites;
    private LayoutEditor editor;
    private String localeTag;
    private final ActivityResultLauncher<Intent> editRequest = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && editor != null) editor.setEditing(true);
            });

    private boolean resumed, covered, fresh, applied;
    private final Runnable render = this::render;
    private final Runnable uncover = () -> {
        covered = false;
        View cover = findViewById(R.id.cover);
        cover.animate().alpha(0).setDuration(180).withEndAction(() -> cover.setVisibility(View.GONE));
        startQueue();
    };

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Languages.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        SplashScreen splash = SplashScreen.installSplashScreen(this);
        super.onCreate(state);
        app = (Launchly) getApplication();
        splash.setKeepOnScreenCondition(() -> !app.ready);
        localeTag = Languages.tag(this);
        fresh = state == null;
        setContentView(R.layout.home);
        Ui.insets(this);
        grid = findViewById(R.id.grid);
        adapter = new GridAdapter(app, grid, false);
        favorites = new GridAdapter(app, findViewById(R.id.dock), false, true);
        editor = new LayoutEditor(this, adapter, favorites, this::render);
        findViewById(R.id.edit).setOnClickListener(v -> {
            if (covered || !app.ready) return;
            if (editor.active()) {
                editor.setEditing(false);
                return;
            }
            app.auto.cancel();
            if (app.security.withoutPin()) editor.setEditing(true);
            else editRequest.launch(new Intent(this, SettingsActivity.class)
                    .putExtra(SettingsActivity.EDIT_LAYOUT, true));
        });
        ImageButton admin = findViewById(R.id.admin);
        admin.setOnClickListener(v -> Toast.makeText(this, R.string.hold, Toast.LENGTH_SHORT).show());
        admin.setOnLongClickListener(v -> {
            if (covered || !app.ready) return true;
            app.auto.cancel();
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (editor.active()) editor.setEditing(false);
                else if (grid.canScrollVertically(-1)) grid.smoothScrollToPosition(0);
                else if (!isHome()
                        && !app.kiosk.enabled()) moveTaskToBack(true);
            }
        });
        app.observe(render);
        app.refresh();
    }

    private boolean isHome() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo info = getPackageManager().resolveActivity(home, 0);
        return info != null && info.activityInfo != null && getPackageName().equals(info.activityInfo.packageName);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        editor.setEditing(false);
        grid.scrollToPosition(0);
    }

    @Override protected void onResume() {
        super.onResume();
        if (android.os.Build.VERSION.SDK_INT < 33 && !localeTag.equals(Languages.tag(this))) {
            recreate();
            return;
        }
        resumed = true;
        applied = false;
        render();
    }

    @Override protected void onPause() {
        resumed = false;
        editor.setEditing(false);
        app.auto.pause();
        super.onPause();
    }

    private void render() {
        if (!app.ready || !resumed) return;
        Config c = app.config.current;
        boolean dark = Ui.dark(this, c);
        int fg = Ui.foreground(dark, c);
        int bg = Ui.background(dark, c);
        findViewById(R.id.root).setBackgroundColor(bg);
        Ui.bars(this, c.status, bg);
        Ui.image(app, findViewById(R.id.wall), c.wallpaper, false);
        for (int id : new int[]{R.id.clock, R.id.date, R.id.emptyTitle, R.id.emptyDesc}) {
            ((TextView) findViewById(id)).setTextColor(fg);
        }
        for (int id : new int[]{R.id.admin, R.id.emptyIcon}) {
            ImageView image = findViewById(id);
            image.setBackgroundTintList(null);
            Ui.round(image, Ui.card(dark), 18);
            image.setColorFilter(Ui.accent(dark));
        }
        Configuration screen = getResources().getConfiguration();
        boolean shortScreen = screen.screenHeightDp < 480;
        LinearLayout time = findViewById(R.id.time);
        int vertical = Ui.dp(this, shortScreen ? 5 : screen.screenHeightDp < 730 ? 10 : 20);
        time.setPadding(0, vertical, 0, vertical);
        time.setOrientation(shortScreen ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        time.setVisibility(!editor.active() && (c.clock || c.date) && screen.screenHeightDp >= 300
                ? View.VISIBLE : View.GONE);
        TextClock clock = findViewById(R.id.clock);
        float clockSize = Math.min(c.senior() ? 68 : 60, (screen.screenWidthDp - 48) / (5.1f * screen.fontScale));
        clock.setTextSize(shortScreen ? 26 : Math.max(24, clockSize));
        clock.setTypeface(android.graphics.Typeface.create(c.senior() ? "sans-serif-medium" : "sans-serif-light",
                android.graphics.Typeface.NORMAL));
        ((TextView) findViewById(R.id.date)).setTextSize(c.senior() && !shortScreen ? 21 : 16);
        clock.setPadding(0, 0, shortScreen ? Ui.dp(this, 12) : 0, 0);
        clock.setVisibility(c.clock ? View.VISIBLE : View.GONE);
        findViewById(R.id.date).setVisibility(c.date ? View.VISIBLE : View.GONE);
        renderLayout(c, dark, fg, shortScreen);
        if (!app.showedSplash) {
            app.showedSplash = true;
            app.reboot = BootReceiver.consume(this);
            if (c.splash) {
                covered = true;
                View cover = findViewById(R.id.cover);
                cover.setBackgroundColor(Color.parseColor(c.splashColor));
                cover.setVisibility(View.VISIBLE);
                ImageView logo = findViewById(R.id.logo);
                Ui.size(logo, Math.min(c.logoSize, Math.min(screen.screenWidthDp, screen.screenHeightDp)));
                Ui.image(app, logo, c.logo, true);
                if (c.logo.isEmpty()) Ui.round(logo, getColor(R.color.brand), c.logoSize / 4);
                cover.postDelayed(uncover, c.duration);
            }
        }
        if (!applied) {
            applied = true;
            if (!app.kiosk.apply(this, c)) Toast.makeText(this, R.string.error, Toast.LENGTH_LONG).show();
        }
        startQueue();
    }

    private void renderLayout(Config c, boolean dark, int fg, boolean shortScreen) {
        boolean edit = editor.active();
        Button button = findViewById(R.id.edit);
        button.setMaxWidth(Ui.dp(this, Math.max(112, getResources().getConfiguration().screenWidthDp - 112)));
        button.setText(edit ? R.string.layout_done : R.string.reorder);
        button.setContentDescription(getString(edit ? R.string.layout_done : R.string.edit_label));
        button.setBackgroundTintList(null);
        int accent = Ui.accent(dark);
        int ink = edit ? Ui.card(dark) : accent;
        Ui.round(button, edit ? accent : Ui.card(dark), 18);
        button.setTextColor(ink);
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(edit ? R.drawable.ic_check : R.drawable.ic_lock, 0, 0, 0);
        button.setCompoundDrawableTintList(ColorStateList.valueOf(ink));
        TextView hint = findViewById(R.id.editHint);
        hint.setVisibility(edit && !shortScreen ? View.VISIBLE : View.GONE);
        hint.setTextColor(fg);
        hint.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_move, 0, 0, 0);
        hint.setCompoundDrawableTintList(ColorStateList.valueOf(fg));
        hint.setCompoundDrawablePadding(Ui.dp(this, 8));
        adapter.update();
        favorites.update();
        boolean hasBar = favorites.getItemCount() > 0;
        View zone = findViewById(R.id.dockZone);
        zone.setVisibility(hasBar || edit ? View.VISIBLE : View.GONE);
        float scale = getResources().getConfiguration().fontScale;
        int height = shortScreen ? 92 : c.senior() ? 134 : 110;
        if (scale > 1 && c.names) height += Math.round(Math.min(1, scale - 1) * 24);
        ViewGroup.LayoutParams params = zone.getLayoutParams();
        params.height = Ui.dp(this, height);
        zone.setLayoutParams(params);
        TextView drop = findViewById(R.id.dropHint);
        drop.setTextColor(accent);
        Ui.round(drop, Ui.card(dark), c.radius);
        drop.setVisibility(!hasBar && edit ? View.VISIBLE : View.GONE);
        boolean empty = app.scanned && adapter.getItemCount() == 0 && (edit || !hasBar);
        findViewById(R.id.empty).setVisibility(empty ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.emptyTitle)).setText(edit ? R.string.drop_here : R.string.empty);
        findViewById(R.id.emptyDesc).setVisibility(edit ? View.GONE : View.VISIBLE);
    }

    private void startQueue() {
        if (app.scanned && resumed && !covered && !editor.active()) app.auto.home(fresh);
    }

    @Override protected void onDestroy() {
        app.remove(render);
        findViewById(R.id.cover).removeCallbacks(uncover);
        super.onDestroy();
    }
}
