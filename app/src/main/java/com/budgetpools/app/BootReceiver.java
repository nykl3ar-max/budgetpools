package com.budgetpools.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Recreates the optional local reminder alarms after the device boots. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Reminders.schedule(context);
        }
    }
}
