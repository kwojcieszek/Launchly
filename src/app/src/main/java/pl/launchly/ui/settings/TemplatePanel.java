package pl.launchly.ui.settings;

import java.util.StringJoiner;
import pl.launchly.*;
import pl.launchly.models.*;

final class TemplatePanel {
    private final SettingsActivity activity;
    private final Launchly app;
    private final Controls ui;

    TemplatePanel(SettingsActivity activity, Launchly app, Controls ui) {
        this.activity = activity;
        this.app = app;
        this.ui = ui;
        option(HomeTemplate.SENIOR, R.drawable.ic_easy, R.string.senior, R.string.senior_hint);
        option(HomeTemplate.CLASSIC, R.drawable.ic_grid, R.string.classic, R.string.classic_hint);
        option(HomeTemplate.COMPACT, R.drawable.ic_compact, R.string.compact, R.string.compact_hint);
        ui.hint(R.string.apply_template);
    }

    private void option(HomeTemplate template, int icon, int title, int details) {
        ui.menu(icon, title, details, () -> {
            if (!app.scanned) {
                activity.message(R.string.wait);
                return;
            }
            String message = activity.getString(R.string.apply_template);
            if (template == HomeTemplate.SENIOR && !app.repository.shortcuts.isEmpty()) {
                StringJoiner names = new StringJoiner(", ");
                for (String id : app.repository.shortcuts.values()) {
                    InstalledApp installed = app.repository.installed.get(id);
                    if (installed != null) names.add(installed.name);
                }
                message += "\n\n" + activity.getString(R.string.template_apps) + "\n" + names;
            }
            ui.dialog = new android.app.AlertDialog.Builder(activity).setTitle(title).setMessage(message)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.apply, (dialog, which) -> {
                        template.apply(app.config.current, app.repository.shortcuts);
                        app.config.save();
                        activity.finish();
                    }).show();
        });
    }
}
