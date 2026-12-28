package com.devicerisk.riskchecker;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

public class RiskCheckerInitProvider extends ContentProvider {

    private static final String TAG = "RiskCheckerInit";

    @Override
    public boolean onCreate() {
        try {
            Context context = getContext();
            if (context == null) {
                return false;
            }
            Context appContext = context.getApplicationContext();
            new RiskChecker(appContext).scan(report -> {
                RiskChecker.setLastAutoScanReport(report);
                Log.d(
                        TAG,
                        "Auto-scan complete: score=" + report.score
                                + ", findings=" + report.findings.size()
                );
            });
        } catch (Exception ignored) {
        }
        return true;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder
    ) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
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

