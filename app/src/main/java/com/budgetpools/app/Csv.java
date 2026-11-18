package com.budgetpools.app;

import android.net.Uri;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** CSV export of all entries. Semicolons and a BOM keep Excel happy. */
public class Csv {

    static void export(final MainActivity a) {
        final List<Tx> entries = a.db.entries("all", 0, null, 0);
        if (entries.isEmpty()) {
            a.toast(a.getString(R.string.csv_empty));
            return;
        }
        a.createCsvFile(new MainActivity.UriResult() {
            @Override
            public void onUri(Uri uri) {
                try {
                    OutputStream out = a.getContentResolver().openOutputStream(uri);
                    if (out == null) {
                        a.toast(a.getString(R.string.csv_failed));
                        return;
                    }
                    write(out, a, entries);
                    out.flush();
                    out.close();
                    a.toast(a.getString(R.string.csv_done, entries.size()));
                } catch (Exception e) {
                    a.toast(a.getString(R.string.csv_failed));
                }
            }
        });
    }

    private static void write(OutputStream out, MainActivity a, List<Tx> entries) throws Exception {
        OutputStreamWriter w = new OutputStreamWriter(out, "UTF-8");
        w.write('\uFEFF');
        w.write("Datum;Art;Kategorie;Pool;Notiz;Betrag\n");
        SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        for (Tx t : entries) {
            String category = t.categoryId > 0 ? Text.categoryName(a, t.categoryId) : "";
            String pool = t.poolId > 0 ? Text.poolName(a, t.poolId) : "";
            w.write(escape(date.format(new Date(t.ts))) + ";"
                    + escape(Text.typeLabel(a, t.type)) + ";"
                    + escape(category) + ";"
                    + escape(pool) + ";"
                    + escape(t.note) + ";"
                    + escape(Money.plain(t.amount)) + "\n");
        }
        w.flush();
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        String clean = value.replace("\r", " ").replace("\n", " ").trim();
        if (clean.contains(";") || clean.contains("\"")) {
            return "\"" + clean.replace("\"", "\"\"") + "\"";
        }
        return clean;
    }
}
