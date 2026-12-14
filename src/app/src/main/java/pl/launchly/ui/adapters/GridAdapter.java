package pl.launchly.ui.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.*;
import java.util.*;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.models.HomeTemplate.Shortcut;
import pl.launchly.utils.Ui;

public final class GridAdapter extends RecyclerView.Adapter<GridAdapter.Tile> {
    public interface Editor {
        void choose(InstalledApp item, String label);
        boolean drag(View source, String id);
    }

    private final Launchly app;
    private final boolean preview, dock;
    private final List<InstalledApp> items = new ArrayList<>();
    private final GridLayoutManager layout;
    private final RecyclerView grid;
    private int cell, rowHeight;
    private Editor editor;

    public GridAdapter(Launchly app, RecyclerView grid, boolean preview) {
        this(app, grid, preview, false);
    }

    public GridAdapter(Launchly app, RecyclerView grid, boolean preview, boolean dock) {
        this.app = app;
        this.grid = grid;
        this.dock = dock;
        this.preview = preview;
        layout = new GridLayoutManager(grid.getContext(), 1,
                dock ? RecyclerView.HORIZONTAL : RecyclerView.VERTICAL, false);
        grid.setLayoutManager(layout);
        grid.setAdapter(this);
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || (!preview && b - t != ob - ot)) grid.post(this::update);
        });
    }

    public void edit(Editor editor) {
        this.editor = editor;
        update();
    }

    public String idAt(int position) {
        return position >= 0 && position < items.size() ? items.get(position).id : null;
    }

    public int indexOf(String id) {
        for (int i = 0; i < items.size(); i++) if (id.equals(idAt(i))) return i;
        return -1;
    }

    public void update() {
        Config c = app.config.current;
        items.clear();
        for (Config.App selected : c.apps) {
            InstalledApp installed = app.repository.installed.get(selected.id);
            if (selected.visible && (preview || selected.dock == dock) && installed != null) items.add(installed);
        }
        if (preview && items.isEmpty()) items.add(new InstalledApp(app.getPackageName(),
                app.getString(R.string.app_name), "", null));
        int available = grid.getWidth() - grid.getPaddingLeft() - grid.getPaddingRight();
        int columns;
        if (dock) {
            int fit = Math.max(1, available / Ui.dp(app, c.senior() ? 116 : 84));
            columns = Math.max(1, Math.min(fit, items.size()));
        } else {
            boolean wide = !preview && c.senior() && c.columns == 2 && available >= Ui.dp(app, 600)
                    && grid.getHeight() < Ui.dp(app, 380);
            int requested = wide ? 4 : c.columns;
            columns = Math.max(1, Math.min(requested, available / Ui.dp(app, 64 + c.spacing)));
            layout.setSpanCount(columns);
        }
        cell = Math.max(1, available / columns);
        rowHeight = 0;
        if (!dock && !preview && c.senior()) {
            int height = grid.getHeight() - grid.getPaddingTop() - grid.getPaddingBottom();
            int rows = columns >= 4 && items.size() <= columns ? 1 : 2;
            rowHeight = Math.min(Ui.dp(app, 216), height / rows - Ui.dp(app, c.spacing));
        }
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return items.size(); }

    @Override public Tile onCreateViewHolder(ViewGroup parent, int type) {
        return new Tile(LayoutInflater.from(parent.getContext()).inflate(R.layout.tile, parent, false));
    }

    @Override public void onBindViewHolder(Tile tile, int position) {
        InstalledApp item = items.get(position);
        Config c = app.config.current;
        View root = tile.itemView;
        Context context = root.getContext();
        boolean senior = c.senior();
        boolean dark = Ui.dark(context, c);
        Shortcut role = senior ? app.repository.role(item.id) : null;
        int color = Ui.foreground(dark, c);
        int gap = Ui.dp(app, dock ? 12 : c.spacing) / 2;
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) root.getLayoutParams();
        params.setMargins(gap, gap, gap, gap);
        params.width = dock ? Math.max(1, cell - 2 * gap) : ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = dock ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT;
        root.setLayoutParams(params);
        root.setMinimumHeight(Math.max(Ui.dp(app, 56), rowHeight));
        int surface = c.background.isEmpty() ? (dark && senior ? 0xFF20344F : Ui.card(dark))
                : ColorUtils.blendARGB(Ui.background(dark, c), color, dark ? .10f : .06f);
        if (role == Shortcut.PHONE || role == Shortcut.SMS) {
            surface = role == Shortcut.PHONE ? 0xFF087855 : 0xFF2058B3;
            color = Color.WHITE;
        } else if (!c.wallpaper.isEmpty()) {
            surface = ColorUtils.setAlphaComponent(surface, 216);
        }
        Ui.round(root, surface, c.radius);
        root.setElevation(Ui.dp(app, senior ? 2 : 0));
        if (editor != null) {
            ((GradientDrawable) root.getBackground()).setStroke(Ui.dp(app, 2),
                    ColorUtils.setAlphaComponent(color, 140), Ui.dp(app, 7), Ui.dp(app, 5));
        }
        int width = Math.round((cell - 2 * gap) / context.getResources().getDisplayMetrics().density);
        int size = Math.max(32, Math.min(c.icon, width - 12));
        boolean shortGrid = !preview && !dock && grid.getHeight() < Ui.dp(app, 190);
        boolean fitRows = senior && c.icon == 76 && rowHeight > 0;
        int pad = Ui.dp(app, dock || (fitRows && rowHeight < Ui.dp(app, 140)) ? 4 : shortGrid ? 6 : 12);
        root.setPadding(0, pad, 0, pad);
        float labelSize = dock ? Math.min(c.textSize, 21) : c.textSize;
        tile.label.setTextSize(labelSize);
        tile.label.setTypeface(Typeface.create(senior ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        if (fitRows) {
            android.graphics.Paint.FontMetricsInt font = tile.label.getPaint().getFontMetricsInt();
            int labelHeight = c.names ? font.bottom - font.top + Ui.dp(app, 8) : 0;
            int space = rowHeight - labelHeight - 2 * pad;
            size = Math.min(size, Math.max(44, (int) (space / context.getResources().getDisplayMetrics().density)));
        }
        if (shortGrid) {
            int height = Math.round(grid.getHeight() / context.getResources().getDisplayMetrics().density);
            int title = c.names ? Math.round(labelSize * 1.4f * context.getResources().getConfiguration().fontScale) + 8 : 0;
            size = Math.max(32, Math.min(size, height - 30 - c.spacing - title));
        }
        if (dock) {
            int height = Math.round(grid.getHeight() / context.getResources().getDisplayMetrics().density);
            int text = c.names ? Math.round(labelSize * 1.4f * context.getResources().getConfiguration().fontScale) + 8 : 0;
            size = Math.max(28, Math.min(size, Math.min(60, height - 20 - text)));
        }
        Ui.size(tile.icon, size);
        String label = item.label(c);
        if (role != null) {
            tile.icon.setTag(null);
            tile.icon.setImageResource(icon(role));
            if (c.app(item.id).alias.isEmpty()) label = context.getString(title(role));
        } else if (item.component != null) app.repository.bind(tile.icon, item);
        else {
            tile.icon.setTag(null);
            tile.icon.setImageResource(R.mipmap.ic_launcher);
        }
        tile.label.setText(label);
        tile.label.setTextColor(color);
        tile.label.setMaxLines(dock ? 1 : 2);
        tile.label.setVisibility(c.names ? View.VISIBLE : View.GONE);
        root.setContentDescription(label);
        root.setOnClickListener(v -> {
            if (editor != null) editor.choose(item, tile.label.getText().toString());
            else if (!preview) app.launcher.launch(item.id);
        });
        root.setOnLongClickListener(editor == null ? null : v -> editor != null && editor.drag(v, item.id));
        root.setLongClickable(editor != null);
    }

    private static int icon(Shortcut role) {
        return switch (role) {
            case PHONE -> R.drawable.quick_phone;
            case SMS -> R.drawable.quick_sms;
            case CONTACTS -> R.drawable.quick_contacts;
            case CAMERA -> R.drawable.quick_camera;
            case PHOTOS -> R.drawable.quick_photos;
            case CALENDAR -> R.drawable.quick_calendar;
        };
    }

    private static int title(Shortcut role) {
        return switch (role) {
            case PHONE -> R.string.phone;
            case SMS -> R.string.sms;
            case CONTACTS -> R.string.contacts;
            case CAMERA -> R.string.camera;
            case PHOTOS -> R.string.photos;
            case CALENDAR -> R.string.calendar;
        };
    }

    static final class Tile extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView label;

        Tile(View view) {
            super(view);
            icon = view.findViewById(R.id.icon);
            label = view.findViewById(R.id.label);
        }
    }
}
