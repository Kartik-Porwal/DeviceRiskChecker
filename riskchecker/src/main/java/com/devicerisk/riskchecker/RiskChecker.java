package com.devicerisk.riskchecker;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RiskChecker {

    private interface CheckSupplier {
        Finding run();
    }

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final ExecutorService SCAN_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "RiskChecker-Scan");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile RiskReport lastAutoScanReport = null;
    private static volatile ScanCallback autoScanListener = null;

    private final Context appContext;

    public RiskChecker(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static RiskReport getLastAutoScanReport() {
        return lastAutoScanReport;
    }

    public static void observeAutoScan(ScanCallback listener) {
        autoScanListener = listener;
        RiskReport existing = lastAutoScanReport;
        if (listener != null && existing != null) {
            MAIN_HANDLER.post(() -> {
                try {
                    listener.onResult(existing);
                } catch (Exception ignored) {
                }
            });
        }
    }

    static void setLastAutoScanReport(RiskReport report) {
        lastAutoScanReport = report;
        ScanCallback listener = autoScanListener;
        if (listener != null && report != null) {
            MAIN_HANDLER.post(() -> {
                try {
                    listener.onResult(report);
                } catch (Exception ignored) {
                }
            });
        }
    }

    public void scan(ScanCallback callback) {
        if (callback == null) {
            return;
        }
        SCAN_EXECUTOR.execute(() -> {
            RiskReport report = runScanInternal();
            MAIN_HANDLER.post(() -> {
                try {
                    callback.onResult(report);
                } catch (Exception ignored) {
                }
            });
        });
    }

    public PermissionResult getAppsByPermissions(List<String> labels) {
        try {
            PermissionMapper.ResolutionResult resolved = PermissionMapper.resolve(labels);
            if (resolved.entries.isEmpty()) {
                return new PermissionResult(Collections.emptyList(), resolved.unknownLabels);
            }

            PackageManager pm = appContext.getPackageManager();
            List<PackageInfo> packages = DeviceChecks.getInstalledPackagesWithPermissions(pm);
            List<AppInfo> matches = new ArrayList<>();

            for (PackageInfo pkgInfo : packages) {
                if (pkgInfo == null || pkgInfo.packageName == null) continue;
                ApplicationInfo appInfo = pkgInfo.applicationInfo;
                if (appInfo == null) continue;

                PermissionMapper.MatchResult match = PermissionMapper.matchPackagePermissions(
                        pkgInfo.requestedPermissions,
                        pkgInfo.requestedPermissionsFlags,
                        resolved.entries,
                        PackageInfo.REQUESTED_PERMISSION_GRANTED
                );
                if (match.matchedLabels.isEmpty()) continue;

                String packageName = pkgInfo.packageName;
                String appName = DeviceChecks.resolveAppLabel(pm, appInfo, packageName);
                Drawable icon = null;
                try {
                    icon = pm.getApplicationIcon(appInfo);
                } catch (Exception ignored) {
                }
                boolean isSystem = DeviceChecks.isSystemApp(appInfo);

                matches.add(new AppInfo(
                        appName,
                        packageName,
                        icon,
                        match.matchedLabels,
                        isSystem,
                        match.grantedLabels
                ));
            }

            matches.sort(
                    Comparator.comparing((AppInfo info) -> info.isSystemApp)
                            .thenComparing(info -> info.appName.toLowerCase(Locale.ROOT))
            );

            return new PermissionResult(matches, resolved.unknownLabels);
        } catch (Exception e) {
            return new PermissionResult(Collections.emptyList(), Collections.emptyList());
        }
    }

    public boolean openAppSettings(String packageName) {
        try {
            if (packageName == null) return false;
            String trimmed = packageName.trim();
            if (trimmed.isEmpty()) return false;

            PackageManager pm = appContext.getPackageManager();
            if (!DeviceChecks.isPackageInstalled(pm, trimmed)) {
                return false;
            }

            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", trimmed, null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            if (intent.resolveActivity(pm) == null) {
                return false;
            }

            appContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    RiskReport runScanInternal() {
        List<Finding> findings = new ArrayList<>();

        addFindingIfPresent(findings, "Developer options check",
                () -> DeviceChecks.checkDeveloperOptions(appContext));
        addFindingIfPresent(findings, "USB debugging check",
                () -> DeviceChecks.checkUsbDebugging(appContext));
        addFindingIfPresent(findings, "Screen lock check",
                () -> DeviceChecks.checkScreenLock(appContext));
        addFindingIfPresent(findings, "Accessibility apps check",
                () -> DeviceChecks.checkAccessibilityApps(appContext));
        addFindingIfPresent(findings, "Overlay apps check",
                () -> DeviceChecks.checkOverlayApps(appContext));
        addFindingIfPresent(findings, "Rooted device check",
                DeviceChecks::checkRootedDevice);
        addFindingIfPresent(findings, "Emulator check",
                DeviceChecks::checkEmulator);

        int score = RiskScorer.calculate(findings);
        return new RiskReport(score, System.currentTimeMillis(), findings);
    }

    private void addFindingIfPresent(List<Finding> findings, String checkName, CheckSupplier check) {
        Finding finding = runCheckSafely(checkName, check);
        if (finding != null) {
            findings.add(finding);
        }
    }

    Finding runCheckSafely(String checkName, CheckSupplier check) {
        try {
            return check.run();
        } catch (Exception e) {
            String message = e.getMessage();
            String reason = (message != null && !message.trim().isEmpty())
                    ? message
                    : e.getClass().getSimpleName();
            return new Finding(
                    "CHECK_FAILED",
                    RiskScorer.SEVERITY_LOW,
                    "Security check failed",
                    checkName + " failed: " + reason
            );
        }
    }
}

