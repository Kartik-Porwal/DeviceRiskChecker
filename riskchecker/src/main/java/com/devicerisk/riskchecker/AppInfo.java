package com.devicerisk.riskchecker;

import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class AppInfo {

    public final String appName;
    public final String packageName;
    public final Drawable icon;
    public final List<String> matchedLabels;
    public final boolean isSystemApp;
    public final Set<String> grantedLabels;

    public AppInfo(
            String appName,
            String packageName,
            Drawable icon,
            List<String> matchedLabels,
            boolean isSystemApp
    ) {
        this(appName, packageName, icon, matchedLabels, isSystemApp, Collections.emptySet());
    }

    public AppInfo(
            String appName,
            String packageName,
            Drawable icon,
            List<String> matchedLabels,
            boolean isSystemApp,
            Set<String> grantedLabels
    ) {
        this.appName = appName == null ? "" : appName;
        this.packageName = packageName == null ? "" : packageName;
        this.icon = icon;
        this.matchedLabels = matchedLabels == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(matchedLabels));
        this.isSystemApp = isSystemApp;
        this.grantedLabels = grantedLabels == null
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(grantedLabels));
    }

    public String getAppName() {
        return appName;
    }

    public String getPackageName() {
        return packageName;
    }

    public Drawable getIcon() {
        return icon;
    }

    public List<String> getMatchedLabels() {
        return matchedLabels;
    }

    public boolean isSystemApp() {
        return isSystemApp;
    }

    public Set<String> getGrantedLabels() {
        return grantedLabels;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppInfo)) return false;
        AppInfo appInfo = (AppInfo) o;
        return isSystemApp == appInfo.isSystemApp
                && Objects.equals(appName, appInfo.appName)
                && Objects.equals(packageName, appInfo.packageName)
                && Objects.equals(icon, appInfo.icon)
                && Objects.equals(matchedLabels, appInfo.matchedLabels)
                && Objects.equals(grantedLabels, appInfo.grantedLabels);
    }

    @Override
    public int hashCode() {
        return Objects.hash(appName, packageName, icon, matchedLabels, isSystemApp, grantedLabels);
    }

    @Override
    public String toString() {
        return "AppInfo{appName='" + appName + '\''
                + ", packageName='" + packageName + '\''
                + ", matchedLabels=" + matchedLabels
                + ", isSystemApp=" + isSystemApp
                + ", grantedLabels=" + grantedLabels + '}';
    }
}

