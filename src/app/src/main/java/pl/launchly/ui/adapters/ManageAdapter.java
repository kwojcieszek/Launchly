package pl.launchly.ui.adapters;

import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.*;
import java.util.*;
import java.util.function.Consumer;
import pl.launchly.*;
import pl.launchly.models.*;
import pl.launchly.utils.Ui;

public final class ManageAdapter extends RecyclerView.Adapter<ManageAdapter.Row> {
    public enum Mode { APPS, ORDER, STARTS }
    private final Mode mode;
    private final Context context;
    private final Launchly app;
    private final Consumer<InstalledApp> edit;
    private final List<InstalledApp> items = new ArrayList<>();
    private boolean dirty;

    public ManageAdapter(Launchly app, Mode mode, RecyclerView list, Consumer<InstalledApp> edit) {
        this.app = app;
        context = list.getContext();
        this.mode = mode;
        this.edit = edit;
        list.setLayoutManager(new LinearLayoutManager(list.getContext()));
        list.setAdapter(this);
        if (mode != Mode.APPS) new ItemTouchHelper(new Drag()).attachToRecyclerView(list);
    }

    public void filter(String query, boolean selectedOnly) {
        Config c = app.config.current;
        Set<String> ids = new LinkedHashSet<>();
        if (mode == Mode.ORDER || (mode == Mode.APPS && selectedOnly)) {
            ids.addAll(c.selectedPackages());
        } else {
            if (mode == Mode.APPS) {
                ids.addAll(app.repository.installed.keySet());
                for (Config.App a : c.apps) ids.add(a.id);
            }
            for (Config.Start start : c.starts) ids.add(start.id);
        }
        String term = query.trim().toLowerCase(Locale.ROOT);
        items.clear();
        for (String id : ids) {
            InstalledApp a = app.repository.installed.get(id);
            if (a == null) a = new InstalledApp(id, id, context.getString(R.string.uninstalled), null);
            String key = a.name + " " + a.id + " " + a.label(c);
            if (key.toLowerCase(Locale.ROOT).contains(term)) items.add(a);
        }
        notifyDataSetChanged();
    }

    @Override public int getItemCount() { return items.size(); }

    @Override public Row onCreateViewHolder(ViewGroup parent, int type) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.row, parent, false);
        Ui.round(view, Ui.card(Ui.dark(view.getContext(), app.config.current)), 16);
        return new Row(view);
    }

    @Override public void onBindViewHolder(Row row, int position) {
        InstalledApp item = items.get(position);
        Config c = app.config.current;
        Config.App selected = c.app(item.id);
        Config.Start start = c.start(item.id);
        boolean shown = selected != null && selected.visible;
        boolean active = start != null && start.enabled;
        app.repository.bind(row.icon, item);
        row.label.setText(item.label(c));
        row.detail.setText(context.getString(R.string.pair, item.id, item.version));
        String auto = context.getString(R.string.auto) + " · " + context.getString(active ? R.string.enabled : R.string.disabled);
        row.meta.setVisibility(View.VISIBLE);
        row.meta.setText(mode == Mode.STARTS ? auto + "  ·  " + start.delay + " ms" :
                context.getString(!shown ? R.string.hidden : selected.dock ? R.string.dock : R.string.shown) + "  /  " + auto);
        row.meta.setTextColor((mode == Mode.STARTS ? active : shown)
                ? Ui.accent(Ui.dark(row.itemView.getContext(), c)) : row.detail.getCurrentTextColor());
        row.itemView.setOnClickListener(v -> edit.accept(item));
        if (mode != Mode.APPS) {
            row.itemView.findViewById(R.id.arrow).setVisibility(View.GONE);
            for (int id : new int[]{R.id.up, R.id.down}) {
                View button = row.itemView.findViewById(id);
                button.setVisibility(View.VISIBLE);
                button.setOnClickListener(v -> {
                    int from = row.getBindingAdapterPosition();
                    move(from, from + (id == R.id.up ? -1 : 1));
                    flush();
                });
            }
        }
    }

    private boolean move(int from, int to) {
        if (from < 0 || to < 0 || from == to || to >= items.size()) return false;
        Config c = app.config.current;
        InstalledApp target = items.get(to);
        InstalledApp item = items.remove(from);
        items.add(to, item);
        if (mode == Mode.ORDER) {
            Config.App source = c.app(item.id);
            int index = c.apps.indexOf(c.app(target.id));
            c.apps.remove(source);
            c.apps.add(index, source);
        } else {
            c.starts.add(to, c.starts.remove(from));
        }
        dirty = true;
        notifyItemMoved(from, to);
        return true;
    }

    public void flush() {
        if (dirty) app.config.save();
        dirty = false;
    }

    private final class Drag extends ItemTouchHelper.SimpleCallback {
        Drag() { super(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0); }

        @Override public boolean onMove(RecyclerView list, RecyclerView.ViewHolder source,
                                        RecyclerView.ViewHolder target) {
            return move(source.getBindingAdapterPosition(), target.getBindingAdapterPosition());
        }

        @Override public void clearView(RecyclerView list, RecyclerView.ViewHolder holder) {
            super.clearView(list, holder);
            flush();
        }

        @Override public void onSwiped(RecyclerView.ViewHolder holder, int direction) {
            notifyItemChanged(holder.getBindingAdapterPosition());
        }
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView label, detail, meta;
        final ImageView icon;

        Row(View v) {
            super(v);
            label = v.findViewById(R.id.label);
            detail = v.findViewById(R.id.detail);
            meta = v.findViewById(R.id.meta);
            icon = v.findViewById(R.id.icon);
        }
    }
}
