package model;

/**
 * Type-safe triage states (replaces error-prone String constants).
 * Each constant carries a display label and a severity rank.
 */
public enum TriageStatus {
    NO_SIGNAL("No Signal", 0),
    NORMAL("Normal", 1),
    WARNING("Warning", 2),
    WARNING_ANOMALY("Warning - Sudden Change", 3),
    CRITICAL_EMERGENCY("CRITICAL EMERGENCY", 4);

    private final String label;
    private final int severity;

    TriageStatus(String label, int severity) {
        this.label = label;
        this.severity = severity;
    }

    public String getLabel() { return label; }
    public int getSeverity() { return severity; }
    public boolean isEmergency() { return this == CRITICAL_EMERGENCY; }
    public boolean isWarning() { return this == WARNING || this == WARNING_ANOMALY; }
}
