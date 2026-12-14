package service;

/** Factory enum used by the UI combo box to choose a HealthAnalyzer implementation. */
public enum AnalyzerType {
    STANDARD("Standard thresholds"),
    AGE_AWARE("Age-aware thresholds");

    private final String label;
    AnalyzerType(String label) { this.label = label; }

    public HealthAnalyzer create(int patientAge) {
        switch (this) {
            case AGE_AWARE: return new AgeAwareTriageEngine(patientAge);
            case STANDARD:
            default:        return new PredictiveTriageEngine();
        }
    }

    @Override public String toString() { return label; }
}
