package com.budgetpools.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Debug builds only. The external tool tools/notify-test.sh broadcasts to this
 * receiver to post the real update notification without waiting for a release.
 * Release builds do not contain this class.
 */
public class UpdateTestReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String tag = intent == null ? null : intent.getStringExtra("tag");
        UpdateChecker.notifyUpdate(context, tag == null || tag.isEmpty() ? "v9.9.9" : tag);
    }
}
