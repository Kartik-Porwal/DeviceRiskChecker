package com.devicerisk.riskchecker;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityManager;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class DeviceChecks {

    private static final String SYSTEM_ALERT_WINDOW = "android.permission.SYSTEM_ALERT_WINDOW";

    private static final List<String> SU_PATHS = Arrays.asList(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su",
            "/su/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/vendor/bin/su"
    );

    private DeviceChecks() {
    }

    static Finding checkDeveloperOptions(Context context) {
        boolean enabled = Settings.Global.getInt(
                context.getContentResolver(),
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
                0
        ) == 1;
        if (!enabled) {
            return null;
        }
        return new Finding(
                "DEVELOPER_OPTIONS_ON",
                RiskScorer.SEVERITY_MEDIUM,
                "Developer options are on",
                "Settings > System > Developer options"
        );
    }

    static Finding checkUsbDebugging(Context context) {
        boolean enabled = Settings.Global.getInt(
                context.getContentResolver(),
                Settings.Global.ADB_ENABLED,
                0
        ) == 1;
        if (!enabled) {
            return null;
        }
        return new Finding(
                "USB_DEBUGGING_ON",
                RiskScorer.SEVERITY_MEDIUM,
                "USB debugging is on",
                "Settings > Developer options > USB debugging"
        );
    }

    static Finding checkScreenLock(Context context) {
        KeyguardManager keyguardManager =
                (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        if (keyguardManager == null) {
            throw new IllegalStateException("KeyguardManager service unavailable");
        }
        if (keyguardManager.isDeviceSecure()) {
            return null;
        }
        return new Finding(
                "NO_SCREEN_LOCK",
                RiskScorer.SEVERITY_MEDIUM,
                "No screen lock set",
                "Set a PIN, pattern, or password in Settings > Security"
        );
    }

    static Finding checkAccessibilityApps(Context context) {
        PackageManager pm = context.getPackageManager();
        String hostPackage = context.getPackageName();
        Set<String> candidatePackages = new LinkedHashSet<>();

        boolean accessibilityEnabled = Settings.Secure.getInt(
                context.getContentResolver(),
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
        ) == 1;
        if (accessibilityEnabled) {
            String rawServices = Settings.Secure.getString(
                    context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (rawServices != null && !rawServices.trim().isEmpty()) {
                String[] entries = rawServices.split(":");
                for (String entry : entries) {
                    String trimmed = entry.trim();
                    int slashIndex = trimmed.indexOf('/');
                    String pkg = slashIndex >= 0 ? trimmed.substring(0, slashIndex).trim() : trimmed;
                    if (!pkg.isEmpty()) {
                        candidatePackages.add(pkg);
                    }
                }
            }
        }

        AccessibilityManager accessibilityManager =
                (AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (accessibilityManager != null) {
            List<AccessibilityServiceInfo> enabledServices =
                    accessibilityManager.getEnabledAccessibilityServiceList(
                            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
                    );
            if (enabledServices != null) {
                for (AccessibilityServiceInfo serviceInfo : enabledServices) {
                    if (serviceInfo != null
                            && serviceInfo.getResolveInfo() != null
                            && serviceInfo.getResolveInfo().serviceInfo != null) {
                        String pkg = serviceInfo.getResolveInfo().serviceInfo.packageName;
                        if (pkg != null && !pkg.trim().isEmpty()) {
                            candidatePackages.add(pkg);
                        }
                    }
                }
            }
        }

        Set<String> appNames = new LinkedHashSet<>();
        for (String pkg : candidatePackages) {
            if (pkg.equals(hostPackage)) continue;
            ApplicationInfo appInfo = getApplicationInfoOrNull(pm, pkg);
            if (appInfo == null || isSystemApp(appInfo)) continue;
            appNames.add(resolveAppLabel(pm, appInfo, pkg));
        }

        if (appNames.isEmpty()) {
            return null;
        }
        List<String> sortedNames = new ArrayList<>(appNames);
        sortedNames.sort(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)));
        return new Finding(
                "ACCESSIBILITY_APPS",
                RiskScorer.SEVERITY_HIGH,
                "Accessibility services are enabled",
                TextUtils.join(", ", sortedNames)
        );
    }

    static Finding checkOverlayApps(Context context) {
        PackageManager pm = context.getPackageManager();
        String hostPackage = context.getPackageName();
        List<PackageInfo> packages = getInstalledPackagesWithPermissions(pm);

        Set<String> appNames = new LinkedHashSet<>();
        for (PackageInfo pkgInfo : packages) {
            if (pkgInfo == null || pkgInfo.packageName == null) continue;
            String pkg = pkgInfo.packageName;
            if (pkg.equals(hostPackage)) continue;
            ApplicationInfo appInfo = pkgInfo.applicationInfo;
            if (appInfo == null || isSystemApp(appInfo)) continue;

            String[] requested = pkgInfo.requestedPermissions;
            if (requested == null) continue;

            boolean requestsOverlay = false;
            for (String perm : requested) {
                if (SYSTEM_ALERT_WINDOW.equalsIgnoreCase(perm)) {
                    requestsOverlay = true;
                    break;
                }
            }
            if (requestsOverlay) {
                appNames.add(resolveAppLabel(pm, appInfo, pkg));
            }
        }

        if (appNames.isEmpty()) {
            return null;
        }
        List<String> sortedNames = new ArrayList<>(appNames);
        sortedNames.sort(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)));
        return new Finding(
                "OVERLAY_APPS",
                RiskScorer.SEVERITY_MEDIUM,
                "Apps can draw over other apps",
                TextUtils.join(", ", sortedNames)
        );
    }

    static Finding checkRootedDevice() {
        for (String path : SU_PATHS) {
            try {
                if (new File(path).exists()) {
                    return new Finding(
                            "DEVICE_ROOTED",
                            RiskScorer.SEVERITY_LOW,
                            "Device may be rooted",
                            "Found su binary at " + path
                    );
                }
            } catch (SecurityException ignored) {
            }
        }
        return null;
    }

    static Finding checkEmulator() {
        String fingerprint = safeLower(Build.FINGERPRINT);
        String model = safeLower(Build.MODEL);
        String manufacturer = safeLower(Build.MANUFACTURER);
        String brand = safeLower(Build.BRAND);
        String device = safeLower(Build.DEVICE);
        String product = safeLower(Build.PRODUCT);
        String hardware = safeLower(Build.HARDWARE);

        boolean isEmulator = fingerprint.startsWith("generic")
                || fingerprint.startsWith("unknown")
                || fingerprint.contains("emulator")
                || model.contains("google_sdk")
                || model.contains("emulator")
                || model.contains("android sdk built for")
                || manufacturer.contains("genymotion")
                || (brand.startsWith("generic") && device.startsWith("generic"))
                || product.contains("sdk_gphone")
                || product.contains("emulator")
                || hardware.contains("goldfish")
                || hardware.contains("ranchu");

        if (!isEmulator) {
            return null;
        }
        return new Finding(
                "RUNNING_ON_EMULATOR",
                RiskScorer.SEVERITY_LOW,
                "Running on an emulator",
                "Detected emulator build (" + Build.MODEL + ")"
        );
    }

    @SuppressWarnings("deprecation")
    static List<PackageInfo> getInstalledPackagesWithPermissions(PackageManager pm) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return pm.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS)
            );
        }
        return pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);
    }

    @SuppressWarnings("deprecation")
    static ApplicationInfo getApplicationInfoOrNull(PackageManager pm, String packageName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L));
            }
            return pm.getApplicationInfo(packageName, 0);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    static boolean isPackageInstalled(PackageManager pm, String packageName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L));
            } else {
                pm.getPackageInfo(packageName, 0);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean isSystemApp(ApplicationInfo appInfo) {
        int flags = appInfo.flags;
        return (flags & ApplicationInfo.FLAG_SYSTEM) != 0
                || (flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
    }

    static String resolveAppLabel(PackageManager pm, ApplicationInfo appInfo, String fallbackPackage) {
        try {
            CharSequence label = pm.getApplicationLabel(appInfo);
            String trimmed = label == null ? "" : label.toString().trim();
            return trimmed.isEmpty() ? fallbackPackage : trimmed;
        } catch (Exception e) {
            return fallbackPackage;
        }
    }

    private static String safeLower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}

