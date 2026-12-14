package pl.launchly.ui.launcher;

import android.app.*;
import android.content.ClipData;
import android.graphics.Color;
import android.view.*;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.ui.adapters.GridAdapter;
import pl.launchly.utils.Ui;

final class LayoutEditor implements GridAdapter.Editor {
    private final Activity home;
    private final Launchly app;
    private final RecyclerView grid, dock;
    private final GridAdapter icons, favorites;
    private final Runnable refresh;
    private AlertDialog menu;
    private boolean editing;
    private View highlight;

    LayoutEditor(Activity home, GridAdapter icons, GridAdapter favorites, Runnable refresh) {
        this.home = home;
        this.app = (Launchly) home.getApplication();
        this.icons = icons;
        this.favorites = favorites;
        this.refresh = refresh;
        grid = home.findViewById(R.id.grid);
        dock = home.findViewById(R.id.dock);
        home.findViewById(R.id.gridZone).setOnDragListener((zone, event) -> handle(zone, event, false));
        home.findViewById(R.id.dockZone).setOnDragListener((zone, event) -> handle(zone, event, true));
    }

    boolean active() { return editing; }

    void setEditing(boolean enabled) {
        if (editing == enabled) return;
        editing = enabled;
        if (menu != null) menu.dismiss();
        clearHighlight();
        icons.edit(enabled ? this : null);
        favorites.edit(enabled ? this : null);
        refresh.run();
    }

    @Override public boolean drag(View source, String id) {
        if (!editing) return false;
        return source.startDragAndDrop(ClipData.newPlainText("", ""), new View.DragShadowBuilder(source),
                new Dragged(id), 0);
    }

    private boolean handle(View zone, DragEvent event, boolean bottom) {
        if (!editing || !(event.getLocalState() instanceof Dragged dragged)) return false;
        RecyclerView list = bottom ? dock : grid;
        GridAdapter adapter = bottom ? favorites : icons;
        float x = event.getX(), y = event.getY();
        View child = list.findChildViewUnder(x, y);
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_LOCATION:
                View next = child == null ? zone : child;
                if (next != highlight) {
                    clearHighlight();
                    highlight = next;
                    highlight.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF9AD7C9));
                    if (child == null) zone.setBackgroundColor(0x33299989);
                }
                int edge = Ui.dp(home, 32);
                float point = bottom ? x : y;
                int length = bottom ? list.getWidth() : list.getHeight();
                int step = point < edge ? -12 : point > length - edge ? 12 : 0;
                if (step != 0) list.scrollBy(bottom ? step : 0, bottom ? 0 : step);
                break;
            case DragEvent.ACTION_DROP:
                clearHighlight();
                String target = child == null ? null : adapter.idAt(list.getChildAdapterPosition(child));
                move(dragged.id, target, bottom);
                break;
            case DragEvent.ACTION_DRAG_EXITED:
            case DragEvent.ACTION_DRAG_ENDED:
                clearHighlight();
                break;
        }
        return true;
    }

    private void clearHighlight() {
        if (highlight == null) return;
        highlight.setBackgroundTintList(null);
        if (highlight.getId() == R.id.gridZone || highlight.getId() == R.id.dockZone) {
            highlight.setBackgroundColor(Color.TRANSPARENT);
        }
        highlight = null;
    }

    @Override public void choose(InstalledApp item, String label) {
        Config.App selected = app.config.current.app(item.id);
        if (!editing || selected == null) return;
        boolean bottom = selected.dock;
        GridAdapter adapter = bottom ? favorites : icons;
        int position = adapter.indexOf(item.id);
        List<String> options = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        options.add(home.getString(bottom ? R.string.to_grid : R.string.to_dock));
        actions.add(() -> move(item.id, null, !bottom));
        for (int delta : new int[]{-1, 1}) {
            String target = adapter.idAt(position + delta);
            if (target == null) continue;
            options.add(home.getString(delta < 0 ? R.string.earlier_icon : R.string.later_icon));
            actions.add(() -> move(item.id, target, bottom));
        }
        menu = new AlertDialog.Builder(home).setTitle(label)
                .setItems(options.toArray(new String[0]), (d, i) -> actions.get(i).run())
                .setNegativeButton(R.string.cancel, null).show();
    }

    private void move(String id, String target, boolean bottom) {
        if (!editing || !app.config.current.move(id, target, bottom)) return;
        app.config.save();
        refresh.run();
        int position = (bottom ? favorites : icons).indexOf(id);
        if (position >= 0) (bottom ? dock : grid).scrollToPosition(position);
    }

    private static final class Dragged {
        final String id;
        Dragged(String id) { this.id = id; }
    }
}
