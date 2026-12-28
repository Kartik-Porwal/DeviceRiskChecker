package com.devicerisk.riskchecker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PermissionMapperTest {

    private static final int GRANTED_FLAG = 2;

    @Test
    public void friendlyNamesIgnoreCaseAndExtraSpaces() {
        PermissionMapper.ResolutionResult result = PermissionMapper.resolve(Arrays.asList(
                "  camera  ",
                "sMs",
                "DRAW   over  other   APPS",
                "  location\t"
        ));

        List<String> labels = new ArrayList<>();
        for (PermissionMapper.ResolvedEntry entry : result.entries) {
            labels.add(entry.label);
        }
        assertEquals(Arrays.asList("Camera", "SMS", "Draw over other apps", "Location"), labels);
        assertTrue(result.unknownLabels.isEmpty());
    }

    @Test
    public void allSevenFriendlyEntriesMapToExactAndroidPermissions() {
        Map<String, Set<String>> expected = new HashMap<>();
        expected.put("Camera", setOf("android.permission.camera"));
        expected.put("Microphone", setOf("android.permission.record_audio"));
        expected.put("Location", setOf(
                "android.permission.access_fine_location",
                "android.permission.access_coarse_location"
        ));
        expected.put("Contacts", setOf("android.permission.read_contacts"));
        expected.put("SMS", setOf(
                "android.permission.read_sms",
                "android.permission.receive_sms",
                "android.permission.send_sms"
        ));
        expected.put("Phone", setOf(
                "android.permission.read_phone_state",
                "android.permission.call_phone"
        ));
        expected.put("Draw over other apps", setOf("android.permission.system_alert_window"));

        PermissionMapper.ResolutionResult result =
                PermissionMapper.resolve(new ArrayList<>(expected.keySet()));
        assertTrue(result.unknownLabels.isEmpty());
        assertEquals(expected.size(), result.entries.size());
        for (PermissionMapper.ResolvedEntry entry : result.entries) {
            assertEquals(expected.get(entry.label), entry.permissionsLowercase);
        }
    }

    @Test
    public void fullPermissionNameIsAcceptedEvenIfNotInTable() {
        PermissionMapper.ResolutionResult result = PermissionMapper.resolve(Arrays.asList(
                " android.permission.INTERNET ",
                "android.permission.CAMERA"
        ));

        List<String> labels = new ArrayList<>();
        for (PermissionMapper.ResolvedEntry entry : result.entries) {
            labels.add(entry.label);
        }
        assertEquals(Arrays.asList("android.permission.INTERNET", "android.permission.CAMERA"), labels);
        assertTrue(result.unknownLabels.isEmpty());
    }

    @Test
    public void unknownNamesReturnedWithoutErrorAndBlanksIgnored() {
        PermissionMapper.ResolutionResult result = PermissionMapper.resolve(Arrays.asList(
                "Camera",
                "",
                "   ",
                null,
                "Camra",
                "camra",
                "android.permission.",
                "Unknown Perm"
        ));

        List<String> labels = new ArrayList<>();
        for (PermissionMapper.ResolvedEntry entry : result.entries) {
            labels.add(entry.label);
        }
        assertEquals(Collections.singletonList("Camera"), labels);
        assertEquals(Arrays.asList("Camra", "android.permission.", "Unknown Perm"), result.unknownLabels);
    }

    @Test
    public void duplicateFriendlyNamesAreDeduplicatedPreservingOrder() {
        PermissionMapper.ResolutionResult result =
                PermissionMapper.resolve(Arrays.asList("camera", "SMS", "CAMERA", "sms"));

        List<String> labels = new ArrayList<>();
        for (PermissionMapper.ResolvedEntry entry : result.entries) {
            labels.add(entry.label);
        }
        assertEquals(Arrays.asList("Camera", "SMS"), labels);
    }

    @Test
    public void matchingChecksAnyPermissionAndReportsGrantStatus() {
        PermissionMapper.ResolutionResult resolved =
                PermissionMapper.resolve(Arrays.asList("Location", "SMS", "Camera"));

        String[] requested = new String[]{
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.READ_SMS"
        };
        int[] flags = new int[]{
                GRANTED_FLAG,
                0
        };

        PermissionMapper.MatchResult match = PermissionMapper.matchPackagePermissions(
                requested, flags, resolved.entries, GRANTED_FLAG
        );

        assertEquals(Arrays.asList("Location", "SMS"), match.matchedLabels);
        assertEquals(setOf("Location"), match.grantedLabels);
    }

    @Test
    public void matchingHandlesNullAndEmptyInputsSafely() {
        PermissionMapper.ResolutionResult resolved =
                PermissionMapper.resolve(Collections.singletonList("Camera"));

        PermissionMapper.MatchResult nullMatch = PermissionMapper.matchPackagePermissions(
                null, null, resolved.entries, GRANTED_FLAG
        );
        assertTrue(nullMatch.matchedLabels.isEmpty());
        assertTrue(nullMatch.grantedLabels.isEmpty());

        PermissionMapper.MatchResult emptyMatch = PermissionMapper.matchPackagePermissions(
                new String[0], new int[0], resolved.entries, GRANTED_FLAG
        );
        assertTrue(emptyMatch.matchedLabels.isEmpty());
        assertTrue(emptyMatch.grantedLabels.isEmpty());
    }

    @Test
    public void matchingHandlesShorterFlagsArrayWithoutCrashing() {
        PermissionMapper.ResolutionResult resolved =
                PermissionMapper.resolve(Arrays.asList("Camera", "SMS"));
        String[] requested = new String[]{
                "android.permission.CAMERA",
                "android.permission.SEND_SMS"
        };
        int[] flags = new int[]{GRANTED_FLAG};

        PermissionMapper.MatchResult match = PermissionMapper.matchPackagePermissions(
                requested, flags, resolved.entries, GRANTED_FLAG
        );

        assertEquals(Arrays.asList("Camera", "SMS"), match.matchedLabels);
        assertEquals(setOf("Camera"), match.grantedLabels);
    }

    private static Set<String> setOf(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }
}

