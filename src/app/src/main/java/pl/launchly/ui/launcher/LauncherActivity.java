package pl.launchly.ui.launcher;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.core.splashscreen.SplashScreen;
import androidx.recyclerview.widget.RecyclerView;
import pl.launchly.*;
import pl.launchly.models.Config;
import pl.launchly.receivers.BootReceiver;
import pl.launchly.ui.adapters.GridAdapter;
import pl.launchly.ui.settings.SettingsActivity;
import pl.launchly.utils.Ui;

public final class LauncherActivity extends ComponentActivity {
    private Launchly app;
    private RecyclerView grid;
    private GridAdapter adapter;
    private boolean resumed, covered, fresh, applied;
    private final Runnable render = this::render;
    private final Runnable uncover = () -> {
        covered = false;
        View cover = findViewById(R.id.cover);
        cover.animate().alpha(0).setDuration(180).withEndAction(() -> cover.setVisibility(View.GONE));
        startQueue();
    };

    @Override protected void onCreate(Bundle state) {
        SplashScreen splash = SplashScreen.installSplashScreen(this);
        super.onCreate(state);
        app = (Launchly) getApplication();
        splash.setKeepOnScreenCondition(() -> !app.ready);
        fresh = state == null;
        setContentView(R.layout.home);
        Ui.insets(this);
        grid = findViewById(R.id.grid);
        adapter = new GridAdapter(app, grid, false);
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
                if (grid.canScrollVertically(-1)) grid.smoothScrollToPosition(0);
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
        grid.scrollToPosition(0);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        applied = false;
        render();
    }

    @Override protected void onPause() {
        resumed = false;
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
        time.setPadding(0, Ui.dp(this, shortScreen ? 5 : 20), 0, Ui.dp(this, shortScreen ? 5 : 20));
        time.setOrientation(shortScreen ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        time.setVisibility((c.clock || c.date) && screen.screenHeightDp >= 260 ? View.VISIBLE : View.GONE);
        TextClock clock = findViewById(R.id.clock);
        clock.setTextSize(shortScreen ? 26 : 60);
        clock.setPadding(0, 0, shortScreen ? Ui.dp(this, 12) : 0, 0);
        clock.setVisibility(c.clock ? View.VISIBLE : View.GONE);
        findViewById(R.id.date).setVisibility(c.date ? View.VISIBLE : View.GONE);
        adapter.update(grid);
        findViewById(R.id.empty).setVisibility(app.scanned && adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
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

    private void startQueue() {
        if (app.scanned && resumed && !covered) app.auto.home(fresh);
    }

    @Override protected void onDestroy() {
        app.remove(render);
        findViewById(R.id.cover).removeCallbacks(uncover);
        super.onDestroy();
    }
}
