package com.budgetpools.app;

import android.app.AlertDialog;
import android.content.DialogInterface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Reads the latest GitHub release. This is the only place in the app that uses
 * the network, and only after the user taps "Check for updates".
 */
public class UpdateChecker {

    private static final String REPO = "nykl3ar-max/Budgetpools";

    private static class Result {
        boolean offline;
        int status;
        String tag = "";
        String apkUrl;
    }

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

    private static Result fetch() {
        Result result = new Result();
        HttpURLConnection connection = null;
        try {
            URL url = new URL("https://api.github.com/repos/" + REPO + "/releases/latest");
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
        if (result.tag == null || result.tag.isEmpty()) {
            Dlg.message(a, title, a.getString(R.string.update_none, installed));
            return;
        }
        if (!isNewer(result.tag, BuildConfig.VERSION_NAME)) {
            Dlg.message(a, title, a.getString(R.string.update_none, installed));
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a);
        b.setTitle(title);
        b.setMessage(a.getString(R.string.update_available, result.tag, installed));
        b.setNegativeButton(a.getString(R.string.update_later), null);
        if (result.apkUrl == null || result.apkUrl.isEmpty()) {
            b.setPositiveButton(a.getString(R.string.action_ok), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    a.toast(a.getString(R.string.update_no_asset));
                }
            });
        } else {
            b.setPositiveButton(a.getString(R.string.update_download), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    a.openUrl(result.apkUrl);
                }
            });
        }
        b.show();
    }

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
