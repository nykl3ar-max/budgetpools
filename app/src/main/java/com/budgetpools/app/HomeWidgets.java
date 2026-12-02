package com.budgetpools.app;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Loads, saves and reorders the custom home widgets. */
public final class HomeWidgets {

    public static final class Item {
        public final HomeWidget widget;
        public boolean enabled;

        Item(HomeWidget widget) {
            this.widget = widget;
        }
    }

    private HomeWidgets() {
    }

    /**
     * Returns every widget in the stored order. New widgets are appended
     * enabled, so an update never hides a section the user has not seen yet.
     */
    public static List<Item> load(Context c) {
        List<Item> items = new ArrayList<Item>();
        List<HomeWidget> seen = new ArrayList<HomeWidget>();
        String spec = Prefs.homeWidgets(c);
        if (spec != null && !spec.isEmpty()) {
            String[] tokens = spec.split(",", -1);
            for (String token : tokens) {
                String[] parts = token.split(":", 2);
                HomeWidget widget = HomeWidget.fromKey(parts[0]);
                if (widget == null || seen.contains(widget)) {
                    continue;
                }
                Item item = new Item(widget);
                item.enabled = parts.length < 2 || !"0".equals(parts[1]);
                items.add(item);
                seen.add(widget);
            }
        }
        for (HomeWidget widget : HomeWidget.values()) {
            if (seen.contains(widget)) {
                continue;
            }
            Item item = new Item(widget);
            item.enabled = true;
            items.add(item);
        }
        return items;
    }

    /** Selected tiles that can actually render right now. Cash is global. */
    public static List<HomeWidget> visible(Context c) {
        List<HomeWidget> out = new ArrayList<HomeWidget>();
        for (Item item : load(c)) {
            if (item.enabled && isVisible(c, item.widget)) {
                out.add(item.widget);
            }
        }
        return out;
    }

    /** Whether a selected tile has everything it needs to appear on the home screen. */
    public static boolean isVisible(Context c, HomeWidget widget) {
        return widget != HomeWidget.CASH || Prefs.cashEnabled(c);
    }

    public static int enabledCount(Context c) {
        int count = 0;
        for (Item item : load(c)) {
            if (item.enabled) {
                count++;
            }
        }
        return count;
    }

    public static void toggle(Context c, HomeWidget widget) {
        List<Item> items = load(c);
        for (Item item : items) {
            if (item.widget == widget) {
                item.enabled = !item.enabled;
                break;
            }
        }
        save(c, items);
    }

    public static void move(Context c, HomeWidget widget, int delta) {
        List<Item> items = load(c);
        int from = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).widget == widget) {
                from = i;
                break;
            }
        }
        int to = from + delta;
        if (from < 0 || to < 0 || to >= items.size()) {
            return;
        }
        Item item = items.remove(from);
        items.add(to, item);
        save(c, items);
    }

    public static void reset(Context c) {
        Prefs.setHomeWidgets(c, "");
    }

    private static void save(Context c, List<Item> items) {
        StringBuilder spec = new StringBuilder();
        for (Item item : items) {
            if (spec.length() > 0) {
                spec.append(',');
            }
            spec.append(item.widget.key).append(':').append(item.enabled ? '1' : '0');
        }
        Prefs.setHomeWidgets(c, spec.toString());
    }
}
