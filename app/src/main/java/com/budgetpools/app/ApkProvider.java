package com.budgetpools.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** Read-only access to the downloaded update inside the app cache. */
public class ApkProvider extends ContentProvider {

    public static Uri uriFor(android.content.Context c, String fileName) {
        return Uri.parse("content://" + c.getPackageName() + ".apk/" + fileName);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (getContext() == null) {
            throw new FileNotFoundException("no context");
        }
        if (!"r".equals(mode)) {
            throw new FileNotFoundException("read-only provider");
        }
        String name = uri.getLastPathSegment();
        if (name == null || !name.endsWith(".apk")) {
            throw new FileNotFoundException("invalid name");
        }
        try {
            File dir = new File(getContext().getCacheDir(), "update").getCanonicalFile();
            File file = new File(dir, name).getCanonicalFile();
            if (!dir.equals(file.getParentFile()) || !file.isFile()) {
                throw new FileNotFoundException("invalid path");
            }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
        } catch (java.io.IOException e) {
            throw new FileNotFoundException("invalid path");
        }
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
