package service;

import model.VitalRecord;

/**
 * Interface for Polymorphic Biometric Risk Evaluation.
 */
public interface HealthAnalyzer {
    String evaluate(int bpm, int spo2, VitalRecord previousRecord);
}
