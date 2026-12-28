package com.devicerisk.riskchecker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class PermissionMapper {

    private static final String FULL_PERMISSION_PREFIX = "android.permission.";

    static final class FriendlyMapping {
        final String canonicalLabel;
        final Set<String> permissions;

        FriendlyMapping(String canonicalLabel, String... permissions) {
            this.canonicalLabel = canonicalLabel;
            Set<String> set = new LinkedHashSet<>();
            set.addAll(Arrays.asList(permissions));
            this.permissions = Collections.unmodifiableSet(set);
        }
    }

    static final class ResolvedEntry {
        final String label;
        final Set<String> permissionsLowercase;

        ResolvedEntry(String label, Set<String> permissionsLowercase) {
            this.label = label;
            this.permissionsLowercase = permissionsLowercase;
        }
    }

    static final class ResolutionResult {
        final List<ResolvedEntry> entries;
        final List<String> unknownLabels;

        ResolutionResult(List<ResolvedEntry> entries, List<String> unknownLabels) {
            this.entries = entries;
            this.unknownLabels = unknownLabels;
        }
    }

    static final class MatchResult {
        final List<String> matchedLabels;
        final Set<String> grantedLabels;

        MatchResult(List<String> matchedLabels, Set<String> grantedLabels) {
            this.matchedLabels = matchedLabels;
            this.grantedLabels = grantedLabels;
        }
    }

    static final List<FriendlyMapping> FRIENDLY_TABLE = Collections.unmodifiableList(Arrays.asList(
            new FriendlyMapping("Camera", "android.permission.CAMERA"),
            new FriendlyMapping("Microphone", "android.permission.RECORD_AUDIO"),
            new FriendlyMapping(
                    "Location",
                    "android.permission.ACCESS_FINE_LOCATION",
                    "android.permission.ACCESS_COARSE_LOCATION"
            ),
            new FriendlyMapping("Contacts", "android.permission.READ_CONTACTS"),
            new FriendlyMapping(
                    "SMS",
                    "android.permission.READ_SMS",
                    "android.permission.RECEIVE_SMS",
                    "android.permission.SEND_SMS"
            ),
            new FriendlyMapping(
                    "Phone",
                    "android.permission.READ_PHONE_STATE",
                    "android.permission.CALL_PHONE"
            ),
            new FriendlyMapping("Draw over other apps", "android.permission.SYSTEM_ALERT_WINDOW")
    ));

    private static final Map<String, FriendlyMapping> LOOKUP_BY_NORMALIZED_NAME;

    static {
        Map<String, FriendlyMapping> map = new HashMap<>();
        for (FriendlyMapping mapping : FRIENDLY_TABLE) {
            map.put(normalizeKey(mapping.canonicalLabel), mapping);
        }
        LOOKUP_BY_NORMALIZED_NAME = Collections.unmodifiableMap(map);
    }

    private PermissionMapper() {
    }

    static String normalizeKey(String input) {
        return input.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    static ResolutionResult resolve(List<String> labels) {
        if (labels == null || labels.isEmpty()) {
            return new ResolutionResult(Collections.emptyList(), Collections.emptyList());
        }

        Map<String, ResolvedEntry> entriesByLabel = new LinkedHashMap<>();
        Map<String, String> unknownByKey = new LinkedHashMap<>();

        for (String raw : labels) {
            if (raw == null) continue;
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) continue;

            String normalized = normalizeKey(trimmed);
            FriendlyMapping friendly = LOOKUP_BY_NORMALIZED_NAME.get(normalized);

            if (friendly != null) {
                if (!entriesByLabel.containsKey(friendly.canonicalLabel)) {
                    Set<String> lowerPerms = new LinkedHashSet<>();
                    for (String perm : friendly.permissions) {
                        lowerPerms.add(perm.toLowerCase(Locale.ROOT));
                    }
                    entriesByLabel.put(
                            friendly.canonicalLabel,
                            new ResolvedEntry(friendly.canonicalLabel, lowerPerms)
                    );
                }
            } else if (isValidFullPermission(trimmed)) {
                if (!entriesByLabel.containsKey(trimmed)) {
                    Set<String> single = Collections.singleton(trimmed.toLowerCase(Locale.ROOT));
                    entriesByLabel.put(trimmed, new ResolvedEntry(trimmed, single));
                }
            } else {
                if (!unknownByKey.containsKey(normalized)) {
                    unknownByKey.put(normalized, trimmed);
                }
            }
        }

        return new ResolutionResult(
                new ArrayList<>(entriesByLabel.values()),
                new ArrayList<>(unknownByKey.values())
        );
    }

    static boolean isValidFullPermission(String trimmed) {
        if (trimmed.length() <= FULL_PERMISSION_PREFIX.length()) {
            return false;
        }
        String prefix = trimmed.substring(0, FULL_PERMISSION_PREFIX.length());
        if (!prefix.equalsIgnoreCase(FULL_PERMISSION_PREFIX)) {
            return false;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (Character.isWhitespace(trimmed.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    static MatchResult matchPackagePermissions(
            String[] requestedPermissions,
            int[] requestedPermissionsFlags,
            List<ResolvedEntry> entries,
            int grantedFlag
    ) {
        if (requestedPermissions == null || requestedPermissions.length == 0
                || entries == null || entries.isEmpty()) {
            return new MatchResult(Collections.emptyList(), Collections.emptySet());
        }

        Map<String, Boolean> permissionGrantState = new HashMap<>(requestedPermissions.length);
        for (int i = 0; i < requestedPermissions.length; i++) {
            String perm = requestedPermissions[i];
            if (perm == null) continue;
            String permLower = perm.toLowerCase(Locale.ROOT);
            boolean isGranted = requestedPermissionsFlags != null
                    && i < requestedPermissionsFlags.length
                    && (requestedPermissionsFlags[i] & grantedFlag) != 0;
            Boolean previous = permissionGrantState.get(permLower);
            permissionGrantState.put(permLower, Boolean.TRUE.equals(previous) || isGranted);
        }

        List<String> matched = new ArrayList<>();
        Set<String> granted = new LinkedHashSet<>();

        for (ResolvedEntry entry : entries) {
            boolean anyRequested = false;
            boolean anyGranted = false;
            for (String targetPerm : entry.permissionsLowercase) {
                Boolean state = permissionGrantState.get(targetPerm);
                if (state != null) {
                    anyRequested = true;
                    if (state) {
                        anyGranted = true;
                    }
                }
            }
            if (anyRequested) {
                matched.add(entry.label);
                if (anyGranted) {
                    granted.add(entry.label);
                }
            }
        }

        return new MatchResult(matched, granted);
    }
}

