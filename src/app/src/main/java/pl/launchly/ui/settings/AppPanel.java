package pl.launchly.ui.settings;

import android.app.AlertDialog;
import android.text.*;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.services.StartPolicy;
import pl.launchly.utils.Ui;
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
    private final RecyclerView list;
    private final Filter filter;

    static final class Filter {
        boolean selectedOnly;
        String query = "";
    }

    AppPanel(SettingsActivity activity, Launchly app, Controls ui, Mode mode, RecyclerView list, Filter filter) {
        this.activity = activity;
        this.app = app;
        this.ui = ui;
        this.mode = mode;
        this.list = list;
        this.filter = filter;
        empty = activity.findViewById(R.id.emptyList);
        config = app.config.current;
        adapter = new ManageAdapter(app, mode, list, this::edit);
        if (mode == Mode.APPS) {
            RadioGroup tabs = ui.add(ui.body, R.layout.app_tabs);
            Ui.round(tabs, Ui.card(ui.dark), 18);
            tabs.check(filter.selectedOnly ? R.id.selectedApps : R.id.allApps);
            styleTabs(tabs);
            tabs.setOnCheckedChangeListener((group, id) -> {
                filter.selectedOnly = id == R.id.selectedApps;
                styleTabs(group);
                refresh();
                list.scrollToPosition(0);
            });
            EditText search = ui.field(ui.body, R.string.search, InputType.TYPE_CLASS_TEXT, 100);
            search.setText(filter.query);
            search.setSelection(search.length());
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filter.query = s.toString();
                    refresh();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
            if (activity.getResources().getConfiguration().screenWidthDp >= 500) {
                Button order = ui.action(activity.findViewById(R.id.settingsHeader), R.string.order,
                        () -> activity.page(R.string.order));
                order.getLayoutParams().width = LinearLayout.LayoutParams.WRAP_CONTENT;
                order.setMaxWidth(Ui.dp(activity, 224));
                order.setPaddingRelative(Ui.dp(activity, 16), 0, Ui.dp(activity, 16), 0);
            } else {
                ui.action(R.string.order, () -> activity.page(R.string.order));
            }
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
        refresh();
    }

    private void styleTabs(RadioGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            RadioButton tab = (RadioButton) group.getChildAt(i);
            boolean active = tab.isChecked();
            Ui.round(tab, active ? Ui.accent(ui.dark) : Ui.card(ui.dark), 14);
            tab.setTextColor(active ? Ui.card(ui.dark) : Ui.accent(ui.dark));
        }
    }

    void refresh() {
        boolean selected = mode == Mode.APPS && filter.selectedOnly;
        String query = mode == Mode.APPS ? filter.query.trim() : "";
        adapter.filter(query, selected);
        boolean noItems = adapter.getItemCount() == 0;
        list.setVisibility(noItems ? View.GONE : View.VISIBLE);
        empty.setVisibility(noItems ? View.VISIBLE : View.GONE);
        if (noItems) {
            if (mode == Mode.ORDER) empty.setText(R.string.no_visible);
            else if (mode == Mode.STARTS) empty.setText(R.string.no_auto);
            else empty.setText(selected && query.isEmpty() ? R.string.empty_selection : R.string.no_apps);
        }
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
