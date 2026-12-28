package com.devicerisk.riskchecker;

import java.util.Objects;

public final class Finding {

    public final String id;
    public final String severity;
    public final String title;
    public final String details;

    public Finding(String id, String severity, String title, String details) {
        this.id = id == null ? "" : id;
        this.severity = severity == null ? "" : severity;
        this.title = title == null ? "" : title;
        this.details = details == null ? "" : details;
    }

    public String getId() {
        return id;
    }

    public String getSeverity() {
        return severity;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Finding)) return false;
        Finding finding = (Finding) o;
        return Objects.equals(id, finding.id)
                && Objects.equals(severity, finding.severity)
                && Objects.equals(title, finding.title)
                && Objects.equals(details, finding.details);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, severity, title, details);
    }

    @Override
    public String toString() {
        return "Finding{id='" + id + '\''
                + ", severity='" + severity + '\''
                + ", title='" + title + '\''
                + ", details='" + details + '\'' + '}';
    }
}

