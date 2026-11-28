package com.budgetpools.app;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The only part of the app that uses the network. It reads the latest GitHub
 * release, downloads the newest APK and hands it to the system installer.
 * The check never runs on its own: it is either started from the settings or by
 * the interval the user picked there.
 */
public class UpdateChecker {

    /**
     * The public repository carries release assets only, so the update check
     * works without publishing the source. The main repository is used as a
     * fallback when it is readable.
     */
    private static final String[] REPOS = {
            "nykl3ar-max/Budgetpools-releases",
            "nykl3ar-max/Budgetpools"
    };

    static final String CHANNEL = "updates";
    static final int NOTIFICATION_ID = 3201;
    private static final long MAX_DOWNLOAD_BYTES = 80L * 1024L * 1024L;
    private static final long DAY = 24L * 60L * 60L * 1000L;

    /** Set while the install permission is missing, resumed on the next resume. */
    private static File pendingApk;

    private interface Progress {
        void onPercent(int percent);
    }

    private static class Result {
        boolean offline;
        int status;
        String tag = "";
        String apkUrl;
    }

    // ------------------------------------------------------------------ checks

    /** Manual check: one tap searches, downloads the newest APK and installs it. */
    public static void check(final MainActivity a) {
        final AlertDialog progress = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.update_checking))
                .setCancelable(false)
                .create();
        progress.show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Result result = fetch();
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        progress.dismiss();
                        present(a, result);
                    }
                });
            }
        }).start();
    }

    /**
     * Runs at most once per chosen interval (daily, weekly, monthly) and posts a
     * notification when a newer version exists. Never downloads by itself.
     */
    public static void autoCheck(final MainActivity a) {
        final String interval = Prefs.updateInterval(a);
        if ("never".equals(interval)) {
            return;
        }
        long period = "daily".equals(interval) ? DAY
                : ("monthly".equals(interval) ? 30L * DAY : 7L * DAY);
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
                        if (a.isFinishing()) {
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
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            JSONObject json = new JSONObject(sb.toString());
            result.tag = json.optString("tag_name", "");
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) {
                        continue;
                    }
                    String name = asset.optString("name", "");
                    if (name.toLowerCase().endsWith(".apk")) {
                        result.apkUrl = asset.optString("browser_download_url", "");
                        break;
                    }
                }
            }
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
        if (result.apkUrl == null || result.apkUrl.isEmpty()) {
            Dlg.message(a, title, a.getString(R.string.update_no_asset));
            return;
        }
        Prefs.setUpdateLastCheck(a, System.currentTimeMillis());
        download(a, result.apkUrl, result.tag);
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
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(
                "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || !nm.areNotificationsEnabled()) {
            return;
        }
        ensureChannel(c);

        Intent open = new Intent(c, MainActivity.class);
        open.putExtra(MainActivity.EXTRA_UPDATE_CHECK, true);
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
                .setAutoCancel(true);
        try {
            nm.notify(NOTIFICATION_ID, b.build());
        } catch (Exception e) {
            // Missing permission is checked above.
        }
    }

    // --------------------------------------------------------------- download

    private static void download(final MainActivity a, final String url, final String tag) {
        final AlertDialog progress = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.update_downloading))
                .setCancelable(false)
                .create();
        progress.show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                File file = null;
                try {
                    file = saveApk(a, url, tag, new Progress() {
                        @Override
                        public void onPercent(final int percent) {
                            a.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    progress.setMessage(a.getString(
                                            R.string.update_downloading_percent, percent));
                                }
                            });
                        }
                    });
                } catch (Exception e) {
                    error = e.getMessage() == null ? e.toString() : e.getMessage();
                }
                final File downloaded = file;
                final String failure = error;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        progress.dismiss();
                        if (failure != null || downloaded == null) {
                            Dlg.message(a, a.getString(R.string.update_title),
                                    a.getString(R.string.update_download_failed, failure));
                            return;
                        }
                        install(a, downloaded);
                    }
                });
            }
        }).start();
    }

    private static File saveApk(MainActivity a, String assetUrl, String tag, Progress progress)
            throws IOException {
        File dir = new File(a.getCacheDir(), "update");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("cache directory unavailable");
        }
        File[] old = dir.listFiles();
        if (old != null) {
            for (File file : old) {
                file.delete();
            }
        }
        String safeTag = tag.replaceAll("[^A-Za-z0-9._-]", "_");
        File target = new File(dir, "Budgetpools-" + safeTag + ".apk");

        HttpURLConnection connection = null;
        try {
            URL url = new URL(assetUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            connection.setRequestProperty("User-Agent", "Budgetpools/" + BuildConfig.VERSION_NAME);
            int code = connection.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code);
            }
            InputStream in = connection.getInputStream();
            FileOutputStream out = new FileOutputStream(target);
            byte[] buffer = new byte[8192];
            long total = 0;
            long length = connection.getContentLength();
            int lastPercent = -1;
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                total += read;
                if (total > MAX_DOWNLOAD_BYTES) {
                    throw new IOException("file too large");
                }
                if (length > 0 && progress != null) {
                    int percent = (int) Math.min(100, total * 100 / length);
                    if (percent >= lastPercent + 5) {
                        lastPercent = percent;
                        progress.onPercent(percent);
                    }
                }
            }
            out.flush();
            out.close();
            in.close();
            if (target.length() < 10000) {
                throw new IOException("incomplete download");
            }
            return target;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ---------------------------------------------------------------- install

    private static boolean canInstall(MainActivity a) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || a.getPackageManager().canRequestPackageInstalls();
    }

    private static void install(final MainActivity a, File file) {
        if (!canInstall(a)) {
            pendingApk = file;
            Dlg.confirm(a, a.getString(R.string.update_permission_title),
                    a.getString(R.string.update_permission_body),
                    a.getString(R.string.update_permission_open), new Dlg.Action() {
                        @Override
                        public void run() {
                            try {
                                Intent intent = new Intent(
                                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                        Uri.parse("package:" + a.getPackageName()));
                                a.startActivity(intent);
                            } catch (Exception e) {
                                a.toast(a.getString(R.string.update_install_failed,
                                        e.getMessage() == null ? "" : e.getMessage()));
                            }
                        }
                    });
            return;
        }
        openInstaller(a, file);
    }

    /** Continues a download that waited for the install permission. */
    public static void resumePendingInstall(MainActivity a) {
        if (pendingApk == null || !canInstall(a)) {
            return;
        }
        File file = pendingApk;
        pendingApk = null;
        if (file.exists()) {
            openInstaller(a, file);
        }
    }

    private static void openInstaller(final MainActivity a, File file) {
        try {
            Uri uri = ApkProvider.uriFor(a, file.getName());
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(intent);
        } catch (Exception e) {
            Dlg.message(a, a.getString(R.string.update_title),
                    a.getString(R.string.update_install_failed,
                            e.getMessage() == null ? "" : e.getMessage()));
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
}
