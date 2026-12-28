package com.devicerisk.riskchecker;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class RiskReport {

    public final int score;
    public final long scannedAt;
    public final List<Finding> findings;

    public RiskReport(int score, long scannedAt, List<Finding> findings) {
        this.score = score;
        this.scannedAt = scannedAt;
        this.findings = findings == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(findings));
    }

    public int getScore() {
        return score;
    }

    public long getScannedAt() {
        return scannedAt;
    }

    public List<Finding> getFindings() {
        return findings;
    }

    public String toJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("score", score);
            root.put("scannedAt", scannedAt);

            JSONArray findingsArray = new JSONArray();
            for (Finding finding : findings) {
                JSONObject item = new JSONObject();
                item.put("id", finding.id);
                item.put("severity", finding.severity);
                item.put("title", finding.title);
                item.put("details", finding.details);
                findingsArray.put(item);
            }
            root.put("findings", findingsArray);
            return root.toString();
        } catch (JSONException e) {
            return "{\"score\":" + score + ",\"scannedAt\":" + scannedAt + ",\"findings\":[]}";
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RiskReport)) return false;
        RiskReport that = (RiskReport) o;
        return score == that.score
                && scannedAt == that.scannedAt
                && Objects.equals(findings, that.findings);
    }

    @Override
    public int hashCode() {
        return Objects.hash(score, scannedAt, findings);
    }

    @Override
    public String toString() {
        return "RiskReport{score=" + score + ", scannedAt=" + scannedAt + ", findings=" + findings + '}';
    }
}

