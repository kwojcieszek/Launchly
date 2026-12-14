package pl.launchly.ui.settings;

import android.app.AlertDialog;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import pl.launchly.*;
import pl.launchly.utils.Ui;

final class Controls {
    private final SettingsActivity activity;
    final LinearLayout body;
    AlertDialog dialog;
    boolean dark;

    Controls(SettingsActivity activity) {
        this.activity = activity;
        body = activity.findViewById(R.id.body);
    }

    @SuppressWarnings("unchecked")
    <T extends View> T add(ViewGroup parent, int layout) {
        T view = (T) activity.getLayoutInflater().inflate(layout, parent, false);
        parent.addView(view);
        return view;
    }

    void menu(int icon, int title, int detail, Runnable run) {
        menu(icon, title, activity.getString(detail), run);
    }

    void menu(int icon, int title, String detail, Runnable run) {
        View row = add(body, R.layout.row);
        Ui.round(row, Ui.card(dark), 16);
        ImageView mark = row.findViewById(R.id.icon);
        mark.setImageResource(icon);
        mark.setColorFilter(Ui.accent(dark));
        int pad = Ui.dp(activity, 10);
        mark.setPadding(pad, pad, pad, pad);
        Ui.round(mark, dark ? 0xFF25453F : 0xFFE0F5ED, 14);
        ((TextView) row.findViewById(R.id.label)).setText(title);
        ((TextView) row.findViewById(R.id.detail)).setText(detail);
        row.setOnClickListener(v -> run.run());
    }

    TextView hint(int resource) {
        TextView text = add(body, R.layout.hint);
        text.setText(resource);
        return text;
    }

    Button action(int title, Runnable run) {
        return action(body, title, run);
    }

    Button action(ViewGroup parent, int title, Runnable run) {
        Button button = add(parent, R.layout.action);
        button.setText(title);
        button.setBackgroundTintList(null);
        Ui.round(button, Ui.card(dark), 14);
        button.setTextColor(Ui.accent(dark));
        button.setOnClickListener(v -> run.run());
        return button;
    }

    Switch toggle(ViewGroup parent, int title, boolean value, Consumer<Boolean> change) {
        Switch toggle = add(parent, R.layout.toggle);
        toggle.setText(title);
        toggle.setChecked(value);
        if (change != null) toggle.setOnCheckedChangeListener((v, checked) -> change.accept(checked));
        return toggle;
    }

    void slider(int title, int min, int max, int value, String unit, IntConsumer change, Runnable save) {
        View group = add(body, R.layout.slider);
        TextView label = group.findViewById(R.id.label);
        SeekBar bar = group.findViewById(R.id.bar);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(value);
        bar.setContentDescription(activity.getText(title));
        String prefix = activity.getString(title);
        label.setText(activity.getString(R.string.measure, prefix, value, unit));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            boolean tracking;
            @Override public void onStartTrackingTouch(SeekBar bar) { tracking = true; }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                tracking = false;
                save.run();
            }
            @Override public void onProgressChanged(SeekBar bar, int n, boolean user) {
                if (!user) return;
                label.setText(activity.getString(R.string.measure, prefix, n, unit));
                change.accept(n);
                if (!tracking) save.run();
            }
        });
    }

    EditText field(ViewGroup parent, int hint, int type, int limit) {
        EditText field = add(parent, R.layout.field);
        field.setHint(hint);
        field.setInputType(type);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        return field;
    }

    LinearLayout form() {
        return (LinearLayout) activity.getLayoutInflater().inflate(R.layout.form, body, false);
    }

    AlertDialog.Builder editor(CharSequence title, LinearLayout form) {
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(form);
        return new AlertDialog.Builder(activity).setTitle(title).setView(scroll)
                .setNegativeButton(R.string.cancel, null);
    }

    void confirm(int title, int message, Runnable run) {
        dialog = new AlertDialog.Builder(activity).setTitle(title).setMessage(message)
                .setPositiveButton(R.string.apply, (d, i) -> run.run())
                .setNegativeButton(R.string.cancel, null).show();
    }

    void dismiss() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}
