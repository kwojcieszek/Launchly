package pl.launchly.ui.adapters;

import android.graphics.Color;
import android.view.*;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.*;
import java.util.*;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.utils.Ui;

public final class GridAdapter extends RecyclerView.Adapter<GridAdapter.Tile> {
    private final Launchly app;
    private final boolean preview;
    private final List<InstalledApp> items = new ArrayList<>();
    private final GridLayoutManager layout;
    private int cell;

    public GridAdapter(Launchly app, RecyclerView grid, boolean preview) {
        this.app = app;
        this.preview = preview;
        layout = new GridLayoutManager(grid.getContext(), 1);
        grid.setLayoutManager(layout);
        grid.setAdapter(this);
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) grid.post(() -> update(grid));
        });
    }

    public void update(RecyclerView grid) {
        Config c = app.config.current;
        int available = grid.getWidth() - grid.getPaddingLeft() - grid.getPaddingRight();
        int columns = Math.max(1, Math.min(c.columns, available / Ui.dp(grid.getContext(), 64 + c.spacing)));
        layout.setSpanCount(columns);
        cell = Math.max(1, available / columns);
        items.clear();
        for (Config.App selected : c.apps) {
            InstalledApp installed = app.repository.installed.get(selected.id);
            if (selected.visible && installed != null) items.add(installed);
        }
        if (preview && items.isEmpty()) items.add(new InstalledApp(app.getPackageName(),
                app.getString(R.string.app_name), "", null));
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
        boolean dark = Ui.dark(root.getContext(), c);
        int color = Ui.foreground(dark, c);
        int gap = Ui.dp(app, c.spacing) / 2;
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) root.getLayoutParams();
        params.setMargins(gap, gap, gap, gap);
        root.setLayoutParams(params);
        int surface = c.background.isEmpty() ? Ui.card(dark)
                : ColorUtils.blendARGB(Ui.background(dark, c), color, dark ? .10f : .06f);
        Ui.round(root, ColorUtils.setAlphaComponent(surface, c.wallpaper.isEmpty() ? 255 : 195), c.radius);
        int size = Math.max(32, Math.min(c.icon, Math.round((cell - 2 * gap) /
                app.getResources().getDisplayMetrics().density) - 12));
        Ui.size(tile.icon, size);
        if (item.component != null) app.repository.bind(tile.icon, item);
        else {
            tile.icon.setTag(null);
            tile.icon.setImageResource(R.mipmap.ic_launcher);
        }
        String label = item.label(c);
        tile.label.setText(label);
        tile.label.setTextSize(c.textSize);
        tile.label.setTextColor(color);
        tile.label.setVisibility(c.names ? View.VISIBLE : View.GONE);
        root.setContentDescription(label);
        root.setOnClickListener(v -> {
            if (!preview) app.launcher.launch(item.id);
        });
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
