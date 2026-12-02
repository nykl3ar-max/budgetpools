package com.budgetpools.app;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

/**
 * The only part of the app that uses the network. It reads the latest public
 * GitHub release and links to its release page. It never downloads or installs
 * an APK, so the app needs no install-packages permission.
 */
public class UpdateChecker {

    /** The public main repository carries the app and its release assets. */
    private static final String[] REPOS = {
            "nykl3ar-max/Budgetpools",
            "nykl3ar-max/Budgetpools-releases"
    };

    static final String CHANNEL = "updates";
    static final int NOTIFICATION_ID = 3201;
    private static final long MAX_METADATA_BYTES = 2L * 1024L * 1024L;
    private static final long DAY = 24L * 60L * 60L * 1000L;
    private static final String API_HOST = "api.github.com";
    private static final String RELEASE_HOST = "github.com";

    private static class Result {
        boolean offline;
        int status;
        String tag = "";
        String releaseUrl = "";
    }

    // ------------------------------------------------------------------ checks

    /** Manual check: fetch the latest release, then open its GitHub page. */
    public static void check(final MainActivity a) {
        final AlertDialog progress = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.update_checking))
                .setCancelable(false)
                .create();
        progress.show();
        Sheet.secureWindow(progress, a);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Result result = fetch();
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        progress.dismiss();
                        if (a.isFinishing() || a.locked || a.appInBackground) {
                            return;
                        }
                        present(a, result);
                    }
                });
            }
        }).start();
    }

    /**
     * Runs at most once per chosen interval (daily, weekly, monthly) and posts a
     * notification when a newer version exists. It never downloads anything.
     */
    public static void autoCheck(final MainActivity a) {
        final String interval = Prefs.updateInterval(a);
        long period;
        if ("daily".equals(interval)) {
            period = DAY;
        } else if ("weekly".equals(interval)) {
            period = 7L * DAY;
        } else if ("monthly".equals(interval)) {
            period = 30L * DAY;
        } else {
            // "never" and unknown values must not trigger a network request.
            return;
        }
        long now = System.currentTimeMillis();
        long last = Prefs.updateLastCheck(a);
        if (last > 0 && now - last < period) {
            return;
        }
        Prefs.setUpdateLastCheck(a, now);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Result result = fetch();
                if (result.offline || result.status != 200) {
                    return;
                }
                if (result.tag == null || result.tag.isEmpty()
                        || !isNewer(result.tag, BuildConfig.VERSION_NAME)) {
                    return;
                }
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (a.isFinishing() || a.locked || a.appInBackground) {
                            return;
                        }
                        notifyUpdate(a, result.tag);
                    }
                });
            }
        }).start();
    }

    private static Result fetch() {
        Result last = new Result();
        for (String repo : REPOS) {
            Result result = fetchRepo(repo);
            if (result.offline) {
                return result;
            }
            if (result.status == 200) {
                return result;
            }
            last = result;
        }
        return last;
    }

    private static Result fetchRepo(String repo) {
        Result result = new Result();
        HttpURLConnection connection = null;
        try {
            URL url = new URL("https://api.github.com/repos/" + repo + "/releases/latest");
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "Budgetpools/" + BuildConfig.VERSION_NAME);
            result.status = connection.getResponseCode();
            if (result.status != 200) {
                return result;
            }
            if (!isAllowedApiUrl(connection.getURL().toString())) {
                throw new IOException("unexpected update host");
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (sb.length() + line.length() > MAX_METADATA_BYTES) {
                        throw new IOException("update metadata too large");
                    }
                    sb.append(line);
                }
            }
            JSONObject json = new JSONObject(sb.toString());
            result.tag = json.optString("tag_name", "");
            result.releaseUrl = json.optString("html_url", "");
        } catch (Exception e) {
            result.offline = true;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return result;
    }

    private static void present(final MainActivity a, Result result) {
        String title = a.getString(R.string.update_title);
        String installed = "v" + BuildConfig.VERSION_NAME;
        if (result.offline) {
            Dlg.message(a, title, a.getString(R.string.update_offline));
            return;
        }
        if (result.status != 200) {
            Dlg.message(a, title, a.getString(R.string.update_unavailable, result.status));
            return;
        }
        if (result.tag == null || result.tag.isEmpty()
                || !isNewer(result.tag, BuildConfig.VERSION_NAME)) {
            Dlg.message(a, title, a.getString(R.string.update_none, installed));
            return;
        }
        if (result.releaseUrl == null || result.releaseUrl.isEmpty()
                || !isAllowedReleaseUrl(result.releaseUrl)) {
            Dlg.message(a, title, a.getString(R.string.update_untrusted_source));
            return;
        }
        Prefs.setUpdateLastCheck(a, System.currentTimeMillis());
        Dlg.confirm(a, title, a.getString(R.string.update_available, result.tag, installed),
                a.getString(R.string.update_download), new Dlg.Action() {
                    @Override
                    public void run() {
                        openRelease(a, result.releaseUrl);
                    }
                });
    }

    private static void openRelease(MainActivity a, String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            a.startActivity(intent);
        } catch (Exception e) {
            Dlg.message(a, a.getString(R.string.update_title),
                    a.getString(R.string.update_open_failed));
        }
    }

    // ----------------------------------------------------------- notification

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                c.getString(R.string.notif_update_channel),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(c.getString(R.string.notif_update_channel_desc));
        nm.createNotificationChannel(channel);
    }

    /** Posts "a new version is available"; tapping opens the update flow. */
    public static void notifyUpdate(Context c, String tag) {
        if (tag == null || tag.isEmpty() || tag.equals(Prefs.updateNotifiedVersion(c))) {
            return;
        }
        boolean permission = Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(
                "android.permission.POST_NOTIFICATIONS") == android.content.pm.PackageManager.PERMISSION_GRANTED;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!permission || nm == null || !nm.areNotificationsEnabled()) {
            // No notification permission/channel: keep the update actionable in the app.
            Prefs.setUpdateNotifiedVersion(c, tag);
            if (c instanceof MainActivity) {
                final MainActivity activity = (MainActivity) c;
                Dlg.confirm(activity, activity.getString(R.string.update_title),
                        activity.getString(R.string.notif_update_body, tag),
                        activity.getString(R.string.update_download), new Dlg.Action() {
                            @Override
                            public void run() {
                                check(activity);
                            }
                        });
            } else {
                Dlg.message(c, c.getString(R.string.update_title),
                        c.getString(R.string.notif_update_body, tag));
            }
            return;
        }
        ensureChannel(c);

        String token = UUID.randomUUID().toString();
        Prefs.setUpdateIntentToken(c, token);
        Intent open = new Intent(c, MainActivity.class);
        open.putExtra(MainActivity.EXTRA_UPDATE_CHECK, true);
        open.putExtra(MainActivity.EXTRA_UPDATE_TOKEN, token);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent content = PendingIntent.getActivity(c, NOTIFICATION_ID, open, flags);

        String text = c.getString(R.string.notif_update_body, tag);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(c, CHANNEL);
        } else {
            b = new Notification.Builder(c);
        }
        b.setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(c.getString(R.string.notif_update_title))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(content)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setLocalOnly(true)
                .setAutoCancel(true);
        try {
            nm.notify(NOTIFICATION_ID, b.build());
            Prefs.setUpdateNotifiedVersion(c, tag);
        } catch (Exception e) {
            Prefs.setUpdateNotifiedVersion(c, tag);
            Dlg.message(c, c.getString(R.string.update_title),
                    c.getString(R.string.notif_update_body, tag));
        }
    }

    // ---------------------------------------------------------------- version

    static boolean isNewer(String remote, String local) {
        int[] r = parse(remote);
        int[] l = parse(local);
        for (int i = 0; i < Math.max(r.length, l.length); i++) {
            int rv = i < r.length ? r[i] : 0;
            int lv = i < l.length ? l[i] : 0;
            if (rv > lv) {
                return true;
            }
            if (rv < lv) {
                return false;
            }
        }
        return false;
    }

    private static int[] parse(String version) {
        String value = version == null ? "" : version.trim();
        if (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        int cut = value.indexOf('-');
        if (cut > 0) {
            value = value.substring(0, cut);
        }
        String[] parts = value.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                out[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", ""));
            } catch (Exception e) {
                out[i] = 0;
            }
        }
        return out;
    }

    private static boolean isAllowedApiUrl(String value) {
        return isAllowedHttpsUrl(value, API_HOST);
    }

    private static boolean isAllowedReleaseUrl(String value) {
        return isAllowedHttpsUrl(value, RELEASE_HOST);
    }

    private static boolean isAllowedHttpsUrl(String value, String expectedHost) {
        try {
            URI uri = new URI(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                return false;
            }
            String host = uri.getHost();
            return host != null && expectedHost.equals(host.toLowerCase(Locale.US));
        } catch (Exception ignored) {
            // Malformed URLs are never used.
        }
        return false;
    }
}
