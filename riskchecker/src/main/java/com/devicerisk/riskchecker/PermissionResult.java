package com.devicerisk.riskchecker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class PermissionResult {

    public final List<AppInfo> apps;
    public final List<String> unknownLabels;

    public PermissionResult(List<AppInfo> apps, List<String> unknownLabels) {
        this.apps = apps == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(apps));
        this.unknownLabels = unknownLabels == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(unknownLabels));
    }

    public List<AppInfo> getApps() {
        return apps;
    }

    public List<String> getUnknownLabels() {
        return unknownLabels;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PermissionResult)) return false;
        PermissionResult that = (PermissionResult) o;
        return Objects.equals(apps, that.apps)
                && Objects.equals(unknownLabels, that.unknownLabels);
    }

    @Override
    public int hashCode() {
        return Objects.hash(apps, unknownLabels);
    }

    @Override
    public String toString() {
        return "PermissionResult{apps=" + apps + ", unknownLabels=" + unknownLabels + '}';
    }
}

