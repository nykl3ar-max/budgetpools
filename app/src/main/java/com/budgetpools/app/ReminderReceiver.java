package com.budgetpools.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

/** Fires once a day and posts only the reminders that are enabled and relevant. */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        // The alarm is a month-transition caller too: update state before the
        // notification reads open/paid fixed costs.
        MonthEngine.ensure(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || !nm.areNotificationsEnabled()) {
            return;
        }
        Reminders.ensureChannel(c);
        String monthKey = MonthEngine.currentKey(c);
        boolean globalAuto = Prefs.autoFixed(c);

        if (Prefs.remindFixed(c)) {
            List<FixedCost> fixed = Db.get(c).fixedCosts();
            int open = 0;
            long sum = 0;
            for (FixedCost f : fixed) {
                boolean automatic = f.auto == 1 || (f.auto == -1 && globalAuto);
                if (!automatic && !monthKey.equals(f.paidMonth)) {
                    open++;
                    sum += f.amount;
                }
            }
            if (open > 0) {
                notify(c, Reminders.ID_FIXED, c.getString(R.string.notif_fixed_title),
                        c.getResources().getQuantityString(R.plurals.notif_fixed_body,
                                open, open, Money.format(sum)));
            }
        }
        if (Prefs.remindDaily(c)) {
            notify(c, Reminders.ID_DAILY, c.getString(R.string.notif_daily_title),
                    c.getString(R.string.notif_daily_body));
        }
    }

    private static void notify(Context c, int id, String title, String text) {
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent content = PendingIntent.getActivity(c, id, open, flags);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(c, Reminders.CHANNEL);
        } else {
            b = new Notification.Builder(c);
        }
        b.setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(content)
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setLocalOnly(true)
                .setAutoCancel(true);
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id, b.build());
        } catch (Exception e) {
            // A missing permission is reported by areNotificationsEnabled above.
        }
    }
}
