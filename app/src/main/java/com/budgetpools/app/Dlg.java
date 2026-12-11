package com.budgetpools.app;

import android.app.Dialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small dialogs built from the app's own sheet, so they match the theme. */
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

    private static View textBody(Context c, String text) {
        LinearLayout body = Comp.col(c);
        TextView t = Comp.text(c, text, Theme.T_BODY, Theme.muted, false);
        t.setLineSpacing(Theme.dp(c, 4), 1f);
        body.addView(t);
        return body;
    }

    public static void message(Context c, String title, String text) {
        Sheet.only(c, title, textBody(c, text), c.getString(R.string.action_ok), null);
    }

    public static void confirm(Context c, String title, String text, String positive,
                               final Action ok) {
        confirmWithDismiss(c, title, text, positive, ok, null);
    }

    /** Same question, with a hook that runs when the sheet is gone. */
    public static Dialog confirmWithDismiss(Context c, String title, String text,
                                            String positive, final Action ok,
                                            final Runnable onDismiss) {
        LinearLayout body = Comp.col(c);
        TextView t = Comp.text(c, text, Theme.T_BODY, Theme.muted, false);
        t.setLineSpacing(Theme.dp(c, 4), 1f);
        body.addView(t);
        Dialog dialog = Sheet.show(c, title, body, positive, new Check() {
            @Override
            public boolean ok() {
                ok.run();
                return true;
            }
        });
        if (onDismiss != null) {
            dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(android.content.DialogInterface d) {
                    onDismiss.run();
                }
            });
        }
        return dialog;
    }

    public static void choose(Context c, String title, String[] items, int selected,
                              final IndexResult cb) {
        LinearLayout body = Comp.col(c);
        final Dialog[] holder = new Dialog[1];
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            LinearLayout row = Comp.row(c);
            row.setMinimumHeight(Theme.dp(c, 48));
            row.setPadding(Theme.dp(c, 8), Theme.dp(c, 12), Theme.dp(c, 8), Theme.dp(c, 12));
            row.addView(Comp.text(c, items[i], Theme.T_BODY, Theme.text, index == selected),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (index == selected) {
                row.addView(Comp.text(c, "\u2713", Theme.T_BODY, Theme.action, true));
            }
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (holder[0] != null) {
                        holder[0].dismiss();
                    }
                    cb.onIndex(index);
                }
            });
            Comp.press(row);
            body.addView(row);
            if (i < items.length - 1) {
                body.addView(Comp.divider(c));
            }
        }
        holder[0] = Sheet.only(c, title, body, c.getString(R.string.action_close),
                new Check() {
                    @Override
                    public boolean ok() {
                        return true;
                    }
                });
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
