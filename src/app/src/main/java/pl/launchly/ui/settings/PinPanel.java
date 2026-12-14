package pl.launchly.ui.settings;

import android.app.AlertDialog;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.text.InputType;
import android.widget.*;
import android.util.Log;
import pl.launchly.*;
import pl.launchly.security.PinHash;
import pl.launchly.utils.Ui;

final class PinPanel {
    private final SettingsActivity activity;
    private final Launchly app;
    private final Controls ui;

    PinPanel(SettingsActivity activity, Launchly app, Controls ui) {
        this.activity = activity;
        this.app = app;
        this.ui = ui;
    }

    void show(boolean change) {
        boolean hasPin = app.security.initialized();
        boolean create = change || !hasPin;
        activity.title(!hasPin ? R.string.pin_create : change ? R.string.pin_change : R.string.pin_enter);
        int type = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        EditText first = ui.field(ui.body, R.string.pin_hint, type, 12);
        EditText second = create ? ui.field(ui.body, R.string.confirm_pin, type, 12) : null;
        TextView error = ui.hint(R.string.pin_hint);
        error.setText("");
        Button button = ui.add(ui.body, R.layout.action);
        button.setText(create ? R.string.save : R.string.open);
        button.setBackgroundTintList(null);
        Ui.round(button, Ui.accent(ui.dark), 14);
        button.setTextColor(ui.dark ? 0xFF102D2A : 0xFFFFFFFF);
        if (!change && !hasPin) {
            ui.action(R.string.pin_skip, () -> {
                if (!button.isEnabled() || app.security.initialized()) return;
                app.security.disablePin();
                activity.unlock(false);
            });
            ui.hint(R.string.pin_open_info);
        }
        button.setOnClickListener(v -> {
            String pin = first.getText().toString();
            if (!PinHash.valid(pin) || (create && !pin.equals(second.getText().toString()))) {
                error.setText(create ? R.string.pin_mismatch : R.string.pin_hint);
                return;
            }
            char[] chars = pin.toCharArray();
            first.setText("");
            if (create) second.setText("");
            button.setEnabled(false);
            error.setText("");
            activity.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(first.getWindowToken(), 0);
            View progress = activity.getLayoutInflater().inflate(R.layout.progress, ui.body, false);
            ((TextView) progress.findViewById(R.id.label)).setText(create ? R.string.saving_pin : R.string.checking_pin);
            ui.dialog = new AlertDialog.Builder(activity).setView(progress).setCancelable(false).show();
            app.pinWorker.execute(() -> {
                boolean valid;
                try {
                    valid = create ? (change || !app.security.initialized()) && app.security.set(chars)
                            : app.security.verify(chars);
                } catch (Exception e) {
                    Log.e("Launchly", "PIN operation failed", e);
                    valid = false;
                }
                boolean ok = valid;
                activity.runOnUiThread(() -> {
                    if (!button.isAttachedToWindow() || activity.isFinishing()) return;
                    ui.dismiss();
                    button.setEnabled(true);
                    if (ok) activity.unlock(change);
                    else if (app.security.remaining() > 0) error.setText(activity.getString(R.string.locked,
                            (app.security.remaining() + 999) / 1000));
                    else error.setText(create ? R.string.error : R.string.pin_wrong);
                });
            });
        });
        (create ? second : first).setOnEditorActionListener((v, action, event) -> {
            if (button.isEnabled()) button.performClick();
            return true;
        });
        first.requestFocus();
    }
}
