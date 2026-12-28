package com.devicerisk.riskchecker;

import static org.junit.Assert.assertEquals;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class RiskScorerAndReportTest {

    @Test
    public void emptyFindingsYieldsPerfectScoreOf100() {
        assertEquals(100, RiskScorer.calculate(Collections.emptyList()));
    }

    @Test
    public void threeMediumFindingsYields55MatchingSpecExample() {
        List<Finding> findings = Arrays.asList(
                new Finding("DEVELOPER_OPTIONS_ON", "MEDIUM", "Developer options are on", "Settings > System > Developer options"),
                new Finding("USB_DEBUGGING_ON", "MEDIUM", "USB debugging is on", "Settings > Developer options > USB debugging"),
                new Finding("OVERLAY_APPS", "MEDIUM", "Apps can draw over other apps", "Truecaller, Facebook")
        );
        assertEquals(55, RiskScorer.calculate(findings));
    }

    @Test
    public void mixedSeveritiesApplyExactPenalties30_15_5() {
        List<Finding> findings = Arrays.asList(
                new Finding("ACCESSIBILITY_APPS", "HIGH", "Accessibility services are enabled", "HelperApp"),
                new Finding("NO_SCREEN_LOCK", "MEDIUM", "No screen lock set", "Set a PIN"),
                new Finding("CHECK_FAILED", "LOW", "Security check failed", "Overlay check failed")
        );
        assertEquals(50, RiskScorer.calculate(findings));
    }

    @Test
    public void scoreNeverDropsBelowZero() {
        List<Finding> findings = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            findings.add(new Finding("ACCESSIBILITY_APPS_" + i, "HIGH", "High risk", "App " + i));
        }
        assertEquals(0, RiskScorer.calculate(findings));
    }

    @Test
    public void toJsonUsesExactRequiredKeysAndValues() throws JSONException {
        RiskReport report = new RiskReport(
                55,
                1795420800000L,
                Arrays.asList(
                        new Finding("DEVELOPER_OPTIONS_ON", "MEDIUM", "Developer options are on", "Settings > System > Developer options"),
                        new Finding("USB_DEBUGGING_ON", "MEDIUM", "USB debugging is on", "Settings > Developer options > USB debugging"),
                        new Finding("OVERLAY_APPS", "MEDIUM", "Apps can draw over other apps", "Truecaller, Facebook")
                )
        );

        JSONObject json = new JSONObject(report.toJson());
        assertEquals(
                new HashSet<>(Arrays.asList("score", "scannedAt", "findings")),
                keysOf(json)
        );
        assertEquals(55, json.getInt("score"));
        assertEquals(1795420800000L, json.getLong("scannedAt"));

        JSONArray findings = json.getJSONArray("findings");
        assertEquals(3, findings.length());

        JSONObject first = findings.getJSONObject(0);
        assertEquals(
                new HashSet<>(Arrays.asList("id", "severity", "title", "details")),
                keysOf(first)
        );
        assertEquals("DEVELOPER_OPTIONS_ON", first.getString("id"));
        assertEquals("MEDIUM", first.getString("severity"));
        assertEquals("Developer options are on", first.getString("title"));
        assertEquals("Settings > System > Developer options", first.getString("details"));
    }

    private static Set<String> keysOf(JSONObject obj) {
        Set<String> keys = new HashSet<>();
        Iterator<String> it = obj.keys();
        while (it.hasNext()) {
            keys.add(it.next());
        }
        return keys;
    }
}

