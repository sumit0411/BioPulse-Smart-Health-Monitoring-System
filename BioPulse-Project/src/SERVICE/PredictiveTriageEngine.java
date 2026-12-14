package service;

import model.VitalRecord;

/**
 * Polymorphic Implementation of HealthAnalyzer:
 * Evaluates Critical Emergency, Warning, Sudden Pulse Anomaly, and Normal states.
 */
public class PredictiveTriageEngine implements HealthAnalyzer {

    @Override
    public String evaluate(int bpm, int spo2, VitalRecord previousRecord) {
        if (bpm <= 0 || spo2 <= 0) {
            return "NO_SIGNAL";
        }

        // Critical clinical thresholds
        if (bpm > 130 || bpm < 45 || spo2 < 90) {
            return "CRITICAL_EMERGENCY";
        }

        // Sudden rhythm jump anomaly detection (e.g., >35 BPM spike in 2 seconds)
        if (previousRecord != null && previousRecord.getBpm() > 0) {
            int delta = Math.abs(bpm - previousRecord.getBpm());
            if (delta >= 35) {
                return "WARNING_ANOMALY";
            }
        }

        // Moderate warning thresholds
        if (bpm > 100 || bpm < 55 || spo2 < 94) {
            return "WARNING";
        }

        return "NORMAL";
    }
}
