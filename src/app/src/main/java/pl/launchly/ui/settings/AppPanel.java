package pl.launchly.ui.settings;

import android.app.AlertDialog;
import android.text.*;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.services.StartPolicy;
import pl.launchly.ui.adapters.ManageAdapter;
import pl.launchly.ui.adapters.ManageAdapter.Mode;

final class AppPanel {
    private final SettingsActivity activity;
    private final Launchly app;
    private final Controls ui;
    private final Config config;
    private final Mode mode;
    private final ManageAdapter adapter;
    private final TextView empty;
    private String query = "";

    AppPanel(SettingsActivity activity, Launchly app, Controls ui, Mode mode, RecyclerView list) {
        this.activity = activity;
        this.app = app;
        this.ui = ui;
        this.mode = mode;
        config = app.config.current;
        adapter = new ManageAdapter(app, mode, list, this::edit);
        if (mode == Mode.APPS) {
            ui.action(R.string.order, () -> activity.page(R.string.order));
            EditText search = ui.field(ui.body, R.string.search, InputType.TYPE_CLASS_TEXT, 100);
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    query = s.toString();
                    refresh();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        } else {
            if (mode == Mode.STARTS) {
                ui.toggle(ui.body, R.string.boot, config.onBoot, value -> {
                    config.onBoot = value;
                    app.config.save();
                });
                ui.toggle(ui.body, R.string.first, config.onFirst, value -> {
                    config.onFirst = value;
                    app.config.save();
                });
                ui.action(R.string.test, () -> {
                    if (StartPolicy.sequence(config).isEmpty()) activity.message(R.string.no_auto);
                    else {
                        app.auto.testRequested = true;
                        activity.finish();
                    }
                });
                ui.action(R.string.add_auto, () -> activity.page(R.string.apps));
                ui.hint(R.string.auto_help);
            }
            ui.hint(R.string.drag);
        }
        empty = ui.hint(mode == Mode.ORDER ? R.string.no_visible :
                mode == Mode.STARTS ? R.string.no_auto : R.string.no_apps);
        refresh();
    }

    void refresh() {
        adapter.filter(query);
        empty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    void flush() { adapter.flush(); }

    private void edit(InstalledApp item) {
        Config.App current = config.app(item.id);
        Config.Start start = config.start(item.id);
        LinearLayout form = ui.form();
        EditText name = ui.field(form, R.string.alias, InputType.TYPE_CLASS_TEXT, 80);
        if (current != null) name.setText(current.alias);
        Switch visible = ui.toggle(form, R.string.visible, current != null && current.visible, null);
        Switch dock = ui.toggle(form, R.string.dock, current != null && current.dock, null);
        dock.setOnCheckedChangeListener((v, checked) -> {
            if (checked) visible.setChecked(true);
        });
        visible.setOnCheckedChangeListener((v, checked) -> {
            if (!checked) dock.setChecked(false);
        });
        Switch auto = ui.toggle(form, R.string.auto, start != null && start.enabled, null);
        TextView hint = ui.add(form, R.layout.hint);
        hint.setText(R.string.delay);
        EditText delay = ui.field(form, R.string.delay, InputType.TYPE_CLASS_NUMBER, 7);
        delay.setText(String.format(java.util.Locale.getDefault(), "%d", start == null ? 0 : start.delay));
        AlertDialog.Builder builder = ui.editor(item.name, form).setPositiveButton(R.string.save, null);
        if (start != null) builder.setNeutralButton(R.string.remove, (d, i) -> {
            config.starts.remove(start);
            save();
        });
        AlertDialog dialog = builder.show();
        ui.dialog = dialog;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int ms;
            try {
                ms = Integer.parseInt(delay.getText().toString());
                if (ms < 0 || ms > 3600000) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                delay.setError(activity.getString(R.string.invalid));
                return;
            }
            String alias = name.getText().toString().trim();
            if (alias.matches("(?s).*\\p{Cntrl}.*")) {
                name.setError(activity.getString(R.string.invalid));
                return;
            }
            if (!visible.isChecked() && alias.isEmpty()) config.apps.remove(current);
            else if (current == null) config.apps.add(new Config.App(item.id, alias, visible.isChecked()));
            else {
                current.alias = alias;
                current.visible = visible.isChecked();
            }
            Config.App saved = config.app(item.id);
            if (saved != null) saved.dock = dock.isChecked();
            if (start != null) {
                start.enabled = auto.isChecked();
                start.delay = ms;
            } else if (auto.isChecked()) config.starts.add(new Config.Start(item.id, ms, true));
            save();
            dialog.dismiss();
        });
    }

    private void save() {
        app.config.save();
        refresh();
    }
}
