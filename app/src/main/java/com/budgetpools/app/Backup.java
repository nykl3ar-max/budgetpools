package com.budgetpools.app;

import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Single-file JSON backup of settings, pools, entries, fixed costs and categories. */
public class Backup {

    public static void export(final MainActivity a) {
        a.createBackupFile(new MainActivity.UriResult() {
            @Override
            public void onUri(final Uri uri) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String error = null;
                        try {
                            String json = buildJson(a);
                            OutputStream out = a.getContentResolver().openOutputStream(uri);
                            if (out == null) {
                                throw new IllegalStateException("no stream");
                            }
                            out.write(json.getBytes("UTF-8"));
                            out.flush();
                            out.close();
                        } catch (Exception e) {
                            error = e.getMessage() == null ? e.toString() : e.getMessage();
                        }
                        final String message = error == null
                                ? a.getString(R.string.backup_saved)
                                : a.getString(R.string.backup_export_failed, error);
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                a.toast(message);
                            }
                        });
                    }
                }).start();
            }
        });
    }

    public static void importBackup(final MainActivity a) {
        a.openBackupFile(new MainActivity.UriResult() {
            @Override
            public void onUri(final Uri uri) {
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String text = null;
                        String error = null;
                        try {
                            InputStream in = a.getContentResolver().openInputStream(uri);
                            if (in == null) {
                                throw new IllegalStateException("no stream");
                            }
                            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                            StringBuilder sb = new StringBuilder();
                            String line;
                            while ((line = reader.readLine()) != null) {
                                sb.append(line);
                            }
                            reader.close();
                            text = sb.toString();
                            JSONObject root = new JSONObject(text);
                            if (!"Budgetpools".equals(root.optString("app"))) {
                                throw new IllegalStateException(a.getString(R.string.backup_invalid));
                            }
                            if (root.optJSONArray("pools") == null) {
                                throw new IllegalStateException(a.getString(R.string.backup_invalid));
                            }
                        } catch (Exception e) {
                            error = e.getMessage() == null ? e.toString() : e.getMessage();
                        }
                        final String content = text;
                        final String failure = error;
                        a.runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (failure != null) {
                                    a.toast(a.getString(R.string.backup_import_failed, failure));
                                    return;
                                }
                                Dlg.confirm(a, a.getString(R.string.settings_import),
                                        a.getString(R.string.backup_import_confirm),
                                        a.getString(R.string.action_confirm), new Dlg.Action() {
                                            @Override
                                            public void run() {
                                                applyImport(a, content);
                                            }
                                        });
                            }
                        });
                    }
                }).start();
            }
        });
    }

    private static void applyImport(final MainActivity a, final String json) {
        String error = null;
        try {
            JSONObject root = new JSONObject(json);
            JSONObject settings = root.optJSONObject("settings");
            JSONArray pools = root.optJSONArray("pools");
            JSONArray entries = root.optJSONArray("entries");
            JSONArray fixed = root.optJSONArray("fixed");
            JSONArray categories = root.optJSONArray("categories");

            a.db.clearForRestore();

            if (settings != null) {
                Iterator<String> keys = settings.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    a.db.put(key, settings.optString(key, ""));
                }
            }
            if (categories != null) {
                for (int i = 0; i < categories.length(); i++) {
                    JSONObject o = categories.getJSONObject(i);
                    Category c = new Category();
                    c.id = o.optLong("id");
                    c.nameDe = o.optString("name_de", "");
                    c.nameEn = o.optString("name_en", "");
                    c.presetKey = o.isNull("preset_key") ? null : o.optString("preset_key", null);
                    c.hidden = o.optInt("hidden", 0) == 1;
                    c.pos = o.optInt("pos", 0);
                    a.db.restoreCategory(c);
                }
            }
            if (pools != null) {
                for (int i = 0; i < pools.length(); i++) {
                    JSONObject o = pools.getJSONObject(i);
                    Pool p = new Pool();
                    p.id = o.optLong("id");
                    p.name = o.optString("name", "");
                    p.budget = o.optLong("budget");
                    p.balance = o.optLong("balance");
                    p.color = o.optInt("color");
                    p.rollover = o.optInt("rollover", -1);
                    p.categoryId = o.optLong("category_id");
                    p.goal = o.optLong("goal");
                    p.pos = o.optInt("pos", i);
                    a.db.restorePool(p);
                }
            }
            if (fixed != null) {
                for (int i = 0; i < fixed.length(); i++) {
                    JSONObject o = fixed.getJSONObject(i);
                    FixedCost f = new FixedCost();
                    f.id = o.optLong("id");
                    f.name = o.optString("name", "");
                    f.amount = o.optLong("amount");
                    f.poolId = o.optLong("pool_id");
                    f.auto = o.optInt("auto", -1);
                    f.paidMonth = o.optString("paid_month", "");
                    f.paidEntryId = o.optLong("paid_entry_id");
                    a.db.restoreFixed(f);
                }
            }
            if (entries != null) {
                for (int i = 0; i < entries.length(); i++) {
                    JSONObject o = entries.getJSONObject(i);
                    Tx t = new Tx();
                    t.id = o.optLong("id");
                    t.type = o.optString("type", "expense");
                    t.amount = o.optLong("amount");
                    t.poolId = o.optLong("pool_id");
                    t.dstPoolId = o.optLong("dst_pool_id");
                    t.categoryId = o.optLong("category_id");
                    t.note = o.optString("note", "");
                    t.ts = o.optLong("ts");
                    t.monthKey = o.optString("month_key", "");
                    a.db.restoreEntry(t);
                }
            }
            a.db.seedPresetsIfMissing();
            Prefs.setOnboarded(a, true);
            if (Prefs.lastMonth(a).isEmpty()) {
                Prefs.setLastMonth(a, MonthEngine.currentKey(a));
            }
        } catch (Exception e) {
            error = e.getMessage() == null ? e.toString() : e.getMessage();
        }
        if (error != null) {
            a.toast(a.getString(R.string.backup_import_failed, error));
            a.render();
            return;
        }
        a.toast(a.getString(R.string.backup_imported));
        a.applyLookAndFeel();
    }

    private static String buildJson(MainActivity a) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Budgetpools");
        root.put("format", 1);
        root.put("version", BuildConfig.VERSION_NAME);
        root.put("exported_at", System.currentTimeMillis());

        JSONObject settings = new JSONObject();
        Map<String, String> all = a.db.allSettings();
        for (Map.Entry<String, String> e : all.entrySet()) {
            settings.put(e.getKey(), e.getValue() == null ? "" : e.getValue());
        }
        root.put("settings", settings);

        JSONArray pools = new JSONArray();
        List<Pool> poolList = a.db.pools();
        for (Pool p : poolList) {
            JSONObject o = new JSONObject();
            o.put("id", p.id);
            o.put("name", p.name);
            o.put("budget", p.budget);
            o.put("balance", p.balance);
            o.put("color", p.color);
            o.put("rollover", p.rollover);
            o.put("category_id", p.categoryId);
            o.put("goal", p.goal);
            o.put("pos", p.pos);
            pools.put(o);
        }
        root.put("pools", pools);

        JSONArray entries = new JSONArray();
        for (Tx t : a.db.entries("all", 0, null, 0)) {
            JSONObject o = new JSONObject();
            o.put("id", t.id);
            o.put("type", t.type);
            o.put("amount", t.amount);
            o.put("pool_id", t.poolId);
            o.put("dst_pool_id", t.dstPoolId);
            o.put("category_id", t.categoryId);
            o.put("note", t.note);
            o.put("ts", t.ts);
            o.put("month_key", t.monthKey == null ? "" : t.monthKey);
            entries.put(o);
        }
        root.put("entries", entries);

        JSONArray fixed = new JSONArray();
        for (FixedCost f : a.db.fixedCosts()) {
            JSONObject o = new JSONObject();
            o.put("id", f.id);
            o.put("name", f.name);
            o.put("amount", f.amount);
            o.put("pool_id", f.poolId);
            o.put("auto", f.auto);
            o.put("paid_month", f.paidMonth);
            o.put("paid_entry_id", f.paidEntryId);
            fixed.put(o);
        }
        root.put("fixed", fixed);

        JSONArray categories = new JSONArray();
        for (Category c : a.db.categories(true)) {
            JSONObject o = new JSONObject();
            o.put("id", c.id);
            o.put("name_de", c.nameDe);
            o.put("name_en", c.nameEn);
            o.put("preset_key", c.presetKey == null ? JSONObject.NULL : c.presetKey);
            o.put("hidden", c.hidden ? 1 : 0);
            o.put("pos", c.pos);
            categories.put(o);
        }
        root.put("categories", categories);

        return root.toString(2);
    }
}
