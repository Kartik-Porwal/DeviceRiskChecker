package com.devicerisk.riskchecker;

import java.util.List;

final class RiskScorer {

    static final String SEVERITY_HIGH = "HIGH";
    static final String SEVERITY_MEDIUM = "MEDIUM";
    static final String SEVERITY_LOW = "LOW";

    static final int MAX_SCORE = 100;
    static final int MIN_SCORE = 0;

    static final int HIGH_PENALTY = 30;
    static final int MEDIUM_PENALTY = 15;
    static final int LOW_PENALTY = 5;

    private RiskScorer() {
    }

    static int calculate(List<Finding> findings) {
        if (findings == null || findings.isEmpty()) {
            return MAX_SCORE;
        }
        int score = MAX_SCORE;
        for (Finding finding : findings) {
            if (finding == null) continue;
            if (SEVERITY_HIGH.equals(finding.severity)) {
                score -= HIGH_PENALTY;
            } else if (SEVERITY_MEDIUM.equals(finding.severity)) {
                score -= MEDIUM_PENALTY;
            } else if (SEVERITY_LOW.equals(finding.severity)) {
                score -= LOW_PENALTY;
            }
        }
        return Math.max(MIN_SCORE, score);
    }
}

