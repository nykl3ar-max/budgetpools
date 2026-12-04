package com.budgetpools.app;

import android.content.Intent;
import android.net.Uri;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Writes the ledger as a semicolon-separated CSV in the app cache and hands it
 * to the chooser. Nothing is uploaded; the person decides where the file goes.
 */
public final class Export {

    private Export() {
    }

    public static void share(MainActivity a) {
        List<Tx> entries = a.db.allEntries();
        if (entries.isEmpty()) {
            a.toast(a.getString(R.string.export_empty));
            return;
        }
        try {
            File dir = new File(a.getCacheDir(), "export");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("cache");
            }
            File file = new File(dir, "budgetpools-buchungen.csv");
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(file), "UTF-8"));
            // Excel opens UTF-8 reliably with a byte order mark.
            writer.write('\uFEFF');
            writer.write("Datum;Art;Betrag;Pool;Zielpool;Kategorie;Notiz");
            writer.write("\r\n");
            SimpleDateFormat date = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY);
            for (Tx tx : entries) {
                writer.write(cell(date.format(new Date(tx.ts))));
                writer.write(';');
                writer.write(cell(Text.typeLabel(a, tx.type)));
                writer.write(';');
                writer.write(cell(String.format(Locale.GERMANY, "%.2f", tx.amount / 100.0d)));
                writer.write(';');
                writer.write(cell(tx.poolId > 0 ? Text.poolName(a, tx.poolId) : ""));
                writer.write(';');
                writer.write(cell(tx.dstPoolId > 0 ? Text.poolName(a, tx.dstPoolId) : ""));
                writer.write(';');
                writer.write(cell(tx.categoryId > 0 ? Text.categoryName(a, tx.categoryId) : ""));
                writer.write(';');
                writer.write(cell(tx.note));
                writer.write("\r\n");
            }
            writer.flush();
            writer.close();

            Uri uri = new Uri.Builder()
                    .scheme("content")
                    .authority(ExportProvider.AUTHORITY)
                    .appendPath(file.getName())
                    .build();
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/csv");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_SUBJECT, a.getString(R.string.export_subject));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(send, a.getString(R.string.export_share)));
        } catch (Exception e) {
            a.toast(a.getString(R.string.export_failed));
        }
    }

    /** Quotes a field only when it contains the delimiter, a quote or a break. */
    private static String cell(String value) {
        String v = value == null ? "" : value;
        if (v.indexOf(';') >= 0 || v.indexOf('"') >= 0
                || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }
}
