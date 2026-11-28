package com.budgetpools.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.widget.ScrollView;

/** Thin wrappers around the platform AlertDialog. */
public class Dlg {

    public interface Action {
        void run();
    }

    public interface Check {
        boolean ok();
    }

    public interface IndexResult {
        void onIndex(int index);
    }

    public interface ColorResult {
        void onColor(int color);
    }

    public static void message(Context c, String title, String text) {
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton(c.getString(R.string.action_ok), null)
                .show();
    }

    public static void confirm(Context c, String title, String text, String positive, final Action ok) {
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setMessage(text)
                .setNegativeButton(c.getString(R.string.action_cancel), null)
                .setPositiveButton(positive, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ok.run();
                    }
                })
                .show();
    }

    public static void choose(Context c, String title, String[] items, int selected, final IndexResult cb) {
        new AlertDialog.Builder(c)
                .setTitle(title)
                .setSingleChoiceItems(items, selected, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        cb.onIndex(which);
                    }
                })
                .setNegativeButton(c.getString(R.string.action_cancel), null)
                .show();
    }

    public static void form(Context c, String title, View body, String positive,
                            final Check check) {
        form(c, title, body, positive, null, null, check);
    }

    public static void form(Context c, String title, View body, String positive,
                            String neutral, final Action neutralAction, final Check check) {
        Sheet.show(c, title, body, positive, neutral, neutralAction, check);
    }
}
