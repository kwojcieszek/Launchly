package pl.launchly.ui.settings;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import java.util.function.*;
import pl.launchly.*;
import pl.launchly.models.Config;
import pl.launchly.ui.adapters.GridAdapter;
import pl.launchly.utils.Ui;

final class AppearancePanel {
    private final SettingsActivity activity;
    private final Launchly app;
    private final Controls ui;
    private final boolean splash;
    private final Config c;
    private final View preview;
    private final RecyclerView grid;
    private final GridAdapter adapter;

    AppearancePanel(SettingsActivity activity, Launchly app, Controls ui, boolean splash) {
        this.activity = activity;
        this.app = app;
        this.ui = ui;
        this.splash = splash;
        c = app.config.current;
        LinearLayout root = activity.findViewById(R.id.root);
        preview = activity.getLayoutInflater().inflate(R.layout.preview, root, false);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) preview.getLayoutParams();
        params.height = Ui.dp(activity, Math.min(210, activity.getResources().getConfiguration().screenHeightDp / 3));
        params.setMarginStart(Ui.dp(activity, 16));
        params.setMarginEnd(Ui.dp(activity, 16));
        root.addView(preview, 1, params);
        grid = preview.findViewById(R.id.grid);
        adapter = new GridAdapter(app, grid, true);
        if (splash) startup();
        else home();
        render();
    }

    private void startup() {
        toggle(R.string.extra, c.splash, b -> c.splash = b);
        slider(R.string.logo_size, 32, 320, c.logoSize, " dp", n -> c.logoSize = n);
        slider(R.string.duration, 100, 15000, c.duration, " ms", n -> c.duration = n);
        color(R.string.background, c.splashColor, "#10221F", s -> c.splashColor = s);
        ui.action(R.string.logo, () -> activity.pick(SettingsActivity.LOGO));
        ui.action(R.string.logo_clear, () -> {
            c.logo = "";
            save();
        });
        ui.hint(R.string.image_help);
    }

    private void home() {
        String[] names = {activity.getString(R.string.system_theme), activity.getString(R.string.light),
                activity.getString(R.string.dark)};
        String[] values = {"system", "light", "dark"};
        int selected = java.util.Arrays.asList(values).indexOf(c.theme);
        ui.action(R.string.theme, () -> ui.dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.theme).setSingleChoiceItems(names, selected, (d, which) -> {
                    c.theme = values[which];
                    app.config.save();
                    d.dismiss();
                    activity.redraw();
                }).show()).setText(activity.getString(R.string.pair, activity.getString(R.string.theme), names[selected]));
        slider(R.string.icon_size, 32, 128, c.icon, " dp", n -> c.icon = n);
        slider(R.string.columns, 1, 12, c.columns, "", n -> c.columns = n);
        slider(R.string.spacing, 0, 48, c.spacing, " dp", n -> c.spacing = n);
        slider(R.string.radius, 0, 48, c.radius, " dp", n -> c.radius = n);
        slider(R.string.text_size, 10, 32, c.textSize, " sp", n -> c.textSize = n);
        toggle(R.string.names, c.names, b -> c.names = b);
        toggle(R.string.clock, c.clock, b -> c.clock = b);
        toggle(R.string.date, c.date, b -> c.date = b);
        toggle(R.string.status, c.status, b -> c.status = b);
        color(R.string.foreground, c.foreground, "", s -> c.foreground = s);
        color(R.string.background, c.background, "", s -> c.background = s);
        ui.action(R.string.wallpaper, () -> activity.pick(SettingsActivity.WALL));
        ui.action(R.string.wallpaper_clear, () -> {
            c.wallpaper = "";
            save();
        });
        ui.hint(R.string.image_help);
    }

    private void render() {
        boolean dark = Ui.dark(activity, c);
        Ui.round(preview, splash ? Color.parseColor(c.splashColor) : Ui.background(dark, c), 18);
        for (int id : new int[]{R.id.clock, R.id.date}) {
            TextView label = preview.findViewById(id);
            label.setTextColor(Ui.foreground(dark, c));
            boolean enabled = id == R.id.clock ? c.clock : c.date;
            label.setVisibility(!splash && enabled ? View.VISIBLE : View.GONE);
        }
        if (splash) {
            grid.setVisibility(View.GONE);
            ImageView image = preview.findViewById(R.id.logo);
            image.setVisibility(View.VISIBLE);
            Ui.image(app, image, c.logo, true);
            Ui.size(image, Math.round(c.logoSize * .55f));
            Ui.round(image, Color.TRANSPARENT, c.logo.isEmpty() ? c.logoSize / 8 : 0);
        } else {
            Ui.image(app, preview.findViewById(R.id.wall), c.wallpaper, false);
            adapter.update(grid);
            Ui.bars(activity, c.status, Ui.background(dark, new Config()));
        }
    }

    private void save() {
        app.config.save();
        render();
    }

    private void slider(int title, int min, int max, int value, String unit, IntConsumer changed) {
        ui.slider(title, min, max, value, unit, n -> {
            changed.accept(n);
            render();
        }, app.config::save);
    }

    private void toggle(int title, boolean value, Consumer<Boolean> change) {
        ui.toggle(ui.body, title, value, b -> {
            change.accept(b);
            save();
        });
    }

    private void color(int title, String value, String fallback, Consumer<String> change) {
        Button button = ui.action(title, () -> openColor(title, value, fallback, change));
        button.setText(activity.getString(R.string.pair, activity.getString(title),
                value.isEmpty() ? activity.getString(R.string.default_value) : value));
    }

    private void openColor(int title, String value, String fallback, Consumer<String> change) {
        LinearLayout form = ui.form();
        EditText field = ui.field(form, R.string.color_hint, InputType.TYPE_CLASS_TEXT, 7);
        field.setText(value);
        Consumer<String> apply = next -> {
            change.accept(next);
            app.config.save();
            activity.redraw();
        };
        AlertDialog dialog = ui.editor(activity.getString(title), form)
                .setNeutralButton(R.string.default_value, (d, i) -> apply.accept(fallback))
                .setPositiveButton(R.string.save, null).show();
        ui.dialog = dialog;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String input = field.getText().toString();
            if (!input.matches("#[0-9a-fA-F]{6}")) field.setError(activity.getString(R.string.invalid));
            else {
                dialog.dismiss();
                apply.accept(input);
            }
        });
    }
}
