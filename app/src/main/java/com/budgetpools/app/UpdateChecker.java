package com.budgetpools.app;

import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * The only part of the app that uses the network. It reads the latest GitHub
 * release, downloads the newest APK and hands it to the system installer.
 * The check never downloads on its own: it is either started from the settings
 * or only fetches release metadata at the interval the user explicitly picked.
 */
public class UpdateChecker {

    /** The public main repository carries the app and its release assets. */
    private static final String[] REPOS = {
            "nykl3ar-max/Budgetpools",
            "nykl3ar-max/Budgetpools-releases"
    };

    static final String CHANNEL = "updates";
    static final int NOTIFICATION_ID = 3201;
    private static final long MAX_DOWNLOAD_BYTES = 80L * 1024L * 1024L;
    private static final long MAX_METADATA_BYTES = 2L * 1024L * 1024L;
    private static final long DAY = 24L * 60L * 60L * 1000L;

    /** GitHub is the only permitted update source, including its asset hosts. */
    private static final String[] ALLOWED_HOSTS = {
            "api.github.com",
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com"
    };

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
        String digest = "";
        long assetSize;
    }

    /** The file was downloaded, but is not a safe update for this installation. */
    private static class VerificationException extends IOException {
        VerificationException(String message) {
            super(message);
        }
    }

    // ------------------------------------------------------------------ checks

    /** Manual check: one tap searches, downloads the newest APK and installs it. */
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
     * notification when a newer version exists. Never downloads by itself.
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
            if (!isAllowedUrl(connection.getURL().toString())) {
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
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) {
                        continue;
                    }
                    String name = asset.optString("name", "");
                    if (name.toLowerCase(Locale.US).endsWith(".apk")) {
                        result.apkUrl = asset.optString("browser_download_url", "");
                        result.digest = asset.optString("digest", "");
                        result.assetSize = asset.optLong("size", 0L);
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
        if (!isAllowedUrl(result.apkUrl)) {
            Dlg.message(a, title, a.getString(R.string.update_untrusted_source));
            return;
        }
        Prefs.setUpdateLastCheck(a, System.currentTimeMillis());
        download(a, result.apkUrl, result.tag, result.digest, result.assetSize);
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
                "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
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

    // --------------------------------------------------------------- download

    private static void download(final MainActivity a, final String url, final String tag,
                                 final String digest, final long assetSize) {
        final AlertDialog progress = new AlertDialog.Builder(a)
                .setMessage(a.getString(R.string.update_downloading))
                .setCancelable(false)
                .create();
        progress.show();
        Sheet.secureWindow(progress, a);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                File file = null;
                try {
                    file = saveApk(a, url, tag, digest, assetSize, new Progress() {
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
                    error = e instanceof VerificationException
                            ? a.getString(R.string.update_verify_failed)
                            : (e.getMessage() == null ? e.toString() : e.getMessage());
                }
                final File downloaded = file;
                final String failure = error;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        progress.dismiss();
                        if (a.isFinishing() || a.locked || a.appInBackground) {
                            return;
                        }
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

    private static File saveApk(MainActivity a, String assetUrl, String tag, String digest,
                                long assetSize, Progress progress) throws IOException {
        if (!isAllowedUrl(assetUrl)) {
            throw new VerificationException("untrusted download source");
        }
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
        boolean complete = false;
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
            if (!isAllowedUrl(connection.getURL().toString())) {
                throw new VerificationException("untrusted redirect");
            }
            long length = connection.getContentLength();
            if (length > MAX_DOWNLOAD_BYTES) {
                throw new IOException("file too large");
            }
            long total = 0;
            int lastPercent = -1;
            try (InputStream in = connection.getInputStream();
                 FileOutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[8192];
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
            }
            if (target.length() < 10000) {
                throw new IOException("incomplete download");
            }
            if (assetSize > 0 && target.length() != assetSize) {
                throw new VerificationException("asset size mismatch");
            }
            verifyDigest(target, digest);
            verifyDownloadedApk(a, target);
            complete = true;
            return target;
        } finally {
            if (!complete) {
                target.delete();
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ------------------------------------------------------------- verification

    /** Verifies the digest GitHub publishes for the release asset, when present. */
    private static void verifyDigest(File file, String digest) throws IOException {
        if (digest == null || digest.trim().isEmpty()) {
            return;
        }
        String value = digest.trim().toLowerCase(Locale.US);
        if (!value.startsWith("sha256:")) {
            throw new VerificationException("unsupported digest");
        }
        String expected = value.substring("sha256:".length());
        if (!expected.matches("[0-9a-f]{64}")) {
            throw new VerificationException("invalid digest");
        }
        String actual = sha256(file);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                actual.getBytes(StandardCharsets.US_ASCII))) {
            throw new VerificationException("digest mismatch");
        }
    }

    /**
     * An APK from GitHub is only installable when it is the same app, is newer,
     * and carries exactly the certificate of the installed app. This also makes
     * a corrupted or tampered download unusable.
     */
    private static void verifyDownloadedApk(MainActivity a, File file) throws IOException {
        PackageManager pm = a.getPackageManager();
        int flags = PackageManager.GET_SIGNATURES;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            flags |= PackageManager.GET_SIGNING_CERTIFICATES;
        }
        PackageInfo archive;
        PackageInfo installed;
        try {
            archive = pm.getPackageArchiveInfo(file.getAbsolutePath(), flags);
            installed = pm.getPackageInfo(a.getPackageName(), flags);
        } catch (Exception e) {
            throw new VerificationException("unreadable APK");
        }
        if (archive == null || archive.packageName == null
                || !a.getPackageName().equals(archive.packageName)) {
            throw new VerificationException("package mismatch");
        }
        long archiveVersion = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? archive.getLongVersionCode() : archive.versionCode;
        if (archiveVersion <= BuildConfig.VERSION_CODE) {
            throw new VerificationException("not newer than installed version");
        }
        Set<String> installedCerts = certificateHashes(installed);
        Set<String> archiveCerts = certificateHashes(archive);
        if (installedCerts.isEmpty() || !installedCerts.equals(archiveCerts)) {
            throw new VerificationException("signing certificate mismatch");
        }
    }

    private static Set<String> certificateHashes(PackageInfo info) throws IOException {
        Signature[] signatures = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && info.signingInfo != null) {
            SigningInfo signing = info.signingInfo;
            signatures = signing.getApkContentsSigners();
        }
        if (signatures == null) {
            signatures = info.signatures;
        }
        Set<String> out = new HashSet<>();
        if (signatures == null) {
            return out;
        }
        for (Signature signature : signatures) {
            out.add(sha256(signature.toByteArray()));
        }
        return out;
    }

    private static String sha256(File file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (Exception e) {
            throw new IOException("SHA-256 unavailable");
        }
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return hex(digest.digest());
    }

    private static String sha256(byte[] data) throws IOException {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (Exception e) {
            throw new IOException("SHA-256 unavailable");
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            out.append(Character.forDigit((b >> 4) & 0xf, 16));
            out.append(Character.forDigit(b & 0xf, 16));
        }
        return out.toString();
    }

    private static boolean isAllowedUrl(String value) {
        try {
            URI uri = new URI(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getUserInfo() != null
                    || (uri.getPort() != -1 && uri.getPort() != 443)) {
                return false;
            }
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            host = host.toLowerCase(Locale.US);
            for (String allowed : ALLOWED_HOSTS) {
                if (allowed.equals(host)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
            // Malformed URLs are never used.
        }
        return false;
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
