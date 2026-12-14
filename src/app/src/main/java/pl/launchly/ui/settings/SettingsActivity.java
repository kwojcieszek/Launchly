package pl.launchly.ui.settings;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.util.Log;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.RecyclerView;
import pl.launchly.*;
import pl.launchly.models.Config;
import pl.launchly.models.HomeTemplate;
import pl.launchly.utils.Languages;
import pl.launchly.services.KioskManager;
import pl.launchly.ui.adapters.ManageAdapter.Mode;
import pl.launchly.utils.Ui;

public final class SettingsActivity extends ComponentActivity {
    public static final String EDIT_LAYOUT = "pl.launchly.EDIT_LAYOUT";

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Languages.wrap(base));
    }

    static final int WALL = 1, LOGO = 2, IMPORT = 3, EXPORT = 4;
    private Launchly app;
    private Controls ui;
    private AppPanel apps;
    private final AppPanel.Filter filter = new AppPanel.Filter();
    private boolean unlocked, started;
    private int section = R.string.admin, operation;
    private Uri pending;
    private final Runnable observer = () -> {
        if (ui == null && started) resumePanel();
        else if (apps != null) apps.refresh();
    };
    private final ActivityResultLauncher<Intent> document = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    pending = result.getData().getData();
                    if (unlocked) processDocument();
                }
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        app = (Launchly) getApplication();
        app.auto.cancel();
        if (state != null) {
            operation = state.getInt("operation");
            filter.selectedOnly = state.getBoolean("selectedOnly");
            filter.query = state.getString("appQuery", "");
            section = state.getInt("page", R.string.admin);
            pending = state.getParcelable("pending");
        }
        unlocked = Boolean.TRUE.equals(getLastCustomNonConfigurationInstance());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { back(); }
        });
    }

    @Override public Object onRetainCustomNonConfigurationInstance() { return unlocked; }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", section);
        out.putBoolean("selectedOnly", filter.selectedOnly);
        out.putString("appQuery", filter.query);
        out.putInt("operation", operation);
        out.putParcelable("pending", pending);
    }

    @Override protected void onStart() {
        super.onStart();
        started = true;
        app.observe(observer);
        if (!app.scanned) app.refresh();
        if (app.ready) resumePanel();
    }

    private void resumePanel() {
        if (app.security.withoutPin()) {
            unlock(false);
            return;
        }
        redraw();
        if (unlocked) processDocument();
    }

    @Override protected void onStop() {
        started = false;
        app.remove(observer);
        if (apps != null) apps.flush();
        if (ui != null) {
            ui.dismiss();
            ui.body.removeAllViews();
            findViewById(R.id.root).setVisibility(View.INVISIBLE);
        }
        if (!isChangingConfigurations()) unlocked = false;
        apps = null;
        ui = null;
        super.onStop();
    }

    void unlock(boolean change) {
        if (!started) return;
        if (getIntent().getBooleanExtra(EDIT_LAYOUT, false)) {
            setResult(RESULT_OK);
            finish();
            return;
        }
        unlocked = true;
        if (change) section = R.string.security;
        redraw();
        processDocument();
    }

    private void back() {
        if (!unlocked || section == R.string.admin) finish();
        else if (section == R.string.order) page(R.string.apps);
        else if (section == R.string.pin_change) page(R.string.security);
        else page(R.string.admin);
    }

    void page(int next) {
        if (next == R.string.admin) {
            filter.selectedOnly = false;
            filter.query = "";
        }
        section = next;
        redraw();
    }

    void title(int id) { ((TextView) findViewById(R.id.title)).setText(id); }

    void redraw() {
        if (!started || !app.ready || isFinishing()) return;
        if (apps != null) apps.flush();
        if (ui != null) {
            ui.dismiss();
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(ui.body.getWindowToken(), 0);
        }
        apps = null;
        boolean dark = Ui.dark(this, app.config.current);
        setTheme(dark ? R.style.LaunchlyDark : R.style.Launchly);
        setContentView(R.layout.settings);
        Ui.insets(this);
        int background = Ui.background(dark, new Config());
        Ui.bars(this, true, background);
        findViewById(R.id.root).setBackgroundColor(background);
        findViewById(R.id.back).setOnClickListener(v -> back());
        ui = new Controls(this);
        ui.dark = dark;
        title(section);
        if (!unlocked || section == R.string.pin_change) {
            new PinPanel(this, app, ui).show(unlocked);
        } else if (section == R.string.admin) {
            menu();
        } else if (section == R.string.apps || section == R.string.order || section == R.string.auto) {
            Mode mode = section == R.string.apps ? Mode.APPS : section == R.string.order ? Mode.ORDER : Mode.STARTS;
            ScrollView header = findViewById(R.id.scroll);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) header.getLayoutParams();
            int height = getResources().getConfiguration().screenHeightDp;
            params.weight = 0;
            int appsHeight = getResources().getConfiguration().screenWidthDp >= 500 ? 116 : 186;
            int maxHeight = mode == Mode.STARTS ? 350 : mode == Mode.APPS ? appsHeight : 110;
            params.height = Ui.dp(this, Math.min(Math.max(70, (height - 110) * 2 / 5), maxHeight));
            header.setLayoutParams(params);
            RecyclerView list = findViewById(R.id.list);
            list.setVisibility(View.VISIBLE);
            apps = new AppPanel(this, app, ui, mode, list, filter);
        } else if (section == R.string.look || section == R.string.splash) {
            new AppearancePanel(this, app, ui, section == R.string.splash);
        } else if (section == R.string.templates) {
            new TemplatePanel(this, app, ui);
        } else if (section == R.string.security) {
            security();
        } else if (section == R.string.system) {
            ui.action(R.string.home, () -> external(new Intent(Settings.ACTION_HOME_SETTINGS)));
            ui.action(R.string.android, () -> external(new Intent(Settings.ACTION_SETTINGS)));
            if (restricted()) ui.hint(R.string.restricted);
        } else if (section == R.string.transfer) {
            ui.hint(R.string.transfer_help);
            ui.action(R.string.export_file, () -> pick(EXPORT));
            ui.action(R.string.import_file, () -> ui.confirm(R.string.import_file, R.string.replace, () -> pick(IMPORT)));
            ui.action(R.string.reset, () -> {
                if (restricted()) message(R.string.restricted);
                else ui.confirm(R.string.reset, R.string.replace, () -> {
                    Config defaults = new Config();
                    HomeTemplate.SENIOR.apply(defaults, app.repository.shortcuts);
                    replace(defaults);
                });
            });
        } else {
            about();
        }
    }

    private void menu() {
        int[][] rows = {
            {R.drawable.ic_grid, R.string.apps, R.string.apps_hint},
            {R.drawable.ic_easy, R.string.templates, R.string.templates_hint},
            {R.drawable.ic_auto, R.string.auto, R.string.auto_hint},
            {R.drawable.ic_look, R.string.look, R.string.look_hint},
            {R.drawable.ic_splash, R.string.splash, R.string.splash_hint},
            {R.drawable.ic_security, R.string.security, R.string.security_hint},
            {R.drawable.ic_tune, R.string.system, R.string.system_hint},
            {R.drawable.ic_transfer, R.string.transfer, R.string.transfer_hint},
            {R.drawable.ic_about, R.string.about, R.string.about_hint}
        };
        for (int[] row : rows) {
            ui.menu(row[0], row[1], row[2], () -> page(row[1]));
            if (row[1] == R.string.look) languageMenu();
        }
        ui.action(R.string.close_panel, this::finish);
    }

    private void languageMenu() {
        String[] tags = {"", "pl", "en", "de", "uk"};
        String[] labels = {getString(R.string.language_auto), "Polski", "English", "Deutsch", "Українська"};
        int selected = Math.max(0, java.util.Arrays.asList(tags).indexOf(Languages.tag(this)));
        ui.menu(R.drawable.ic_language, R.string.language, labels[selected], () ->
                ui.dialog = new AlertDialog.Builder(this).setTitle(R.string.language)
                        .setSingleChoiceItems(labels, selected, (dialog, index) -> {
                            dialog.dismiss();
                            Languages.apply(this, tags[index]);
                        }).show());
    }

    private void security() {
        boolean hasPin = app.security.initialized();
        ui.action(hasPin ? R.string.pin_change : R.string.pin_create, () -> page(R.string.pin_change));
        if (!hasPin) {
            ui.hint(R.string.pin_open_info);
        } else if (app.kiosk.enabled()) {
            ui.hint(R.string.pin_kiosk);
        } else {
            ui.action(R.string.pin_disable, () -> ui.confirm(R.string.pin_disable, R.string.pin_open_info, () -> {
                app.security.disablePin();
                redraw();
            }));
        }
        boolean owner = app.kiosk.owner();
        ui.hint(owner ? R.string.owner : R.string.normal);
        int description = owner ? R.string.managed_info : R.string.standard_info;
        ui.hint(description);
        if (restricted()) ui.action(owner ? R.string.exit : R.string.unpin, () -> kiosk(KioskManager.Command.EXIT));
        else if (owner && !hasPin) ui.hint(R.string.pin_kiosk);
        else {
            int label = owner ? R.string.enter : R.string.pinning;
            ui.action(label, () -> ui.confirm(label, description,
                    () -> kiosk(owner ? KioskManager.Command.ENTER : KioskManager.Command.PIN)));
        }
    }

    private boolean restricted() {
        return app.kiosk.enabled() || app.kiosk.state() != ActivityManager.LOCK_TASK_MODE_NONE;
    }

    private void kiosk(KioskManager.Command command) {
        app.kiosk.pending = command;
        finish();
    }

    private void about() {
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            ui.hint(R.string.app_name).setText(getString(R.string.version, getString(R.string.app_name),
                    version, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL));
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            Log.w("Launchly", "Missing version", e);
        }
        ui.hint(app.kiosk.owner() ? R.string.owner : R.string.normal);
        ui.hint(R.string.offline);
    }

    private void external(Intent intent) {
        if (restricted()) {
            message(R.string.restricted);
            return;
        }
        try {
            if (intent.hasCategory(Intent.CATEGORY_OPENABLE)) document.launch(intent);
            else startActivity(intent);
        } catch (RuntimeException e) {
            message(R.string.error);
        }
    }

    void pick(int kind) {
        operation = kind;
        Intent intent = new Intent(kind == EXPORT ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(kind == EXPORT || kind == IMPORT ? "application/json" : "image/*");
        if (kind == EXPORT) intent.putExtra(Intent.EXTRA_TITLE, "launchly.json");
        external(intent);
    }

    private void processDocument() {
        if (pending == null || !unlocked) return;
        Uri uri = pending;
        pending = null;
        int kind = operation;
        if (!"content".equals(uri.getScheme()) || restricted()) {
            message(R.string.invalid_file);
            return;
        }
        Config snapshot = app.config.current.copy();
        busy();
        app.io.execute(() -> {
            try {
                if (kind == EXPORT) {
                    app.config.writeDocument(uri, snapshot);
                    runOnUiThread(() -> complete(R.string.done));
                } else {
                    if (kind == LOGO) snapshot.logo = app.config.images.importImage(uri, true);
                    if (kind == WALL) snapshot.wallpaper = app.config.images.importImage(uri, false);
                    Config next = kind == IMPORT ? app.config.readDocument(uri) : snapshot;
                    runOnUiThread(() -> {
                        if (started && unlocked) replace(next);
                    });
                }
            } catch (Exception e) {
                Log.w("Launchly", "Document rejected: " + e.getClass().getSimpleName());
                runOnUiThread(() -> complete(R.string.invalid_file));
            }
        });
    }

    private void busy() {
        ui.dismiss();
        ui.dialog = new AlertDialog.Builder(this).setMessage(R.string.wait).setCancelable(false).show();
    }

    private void replace(Config next) {
        busy();
        app.config.replace(next, ok -> complete(ok ? R.string.done : R.string.error));
    }

    private void complete(int result) {
        if (!started || !unlocked) return;
        message(result);
        redraw();
    }

    void message(int id) { Toast.makeText(this, id, Toast.LENGTH_LONG).show(); }
}
