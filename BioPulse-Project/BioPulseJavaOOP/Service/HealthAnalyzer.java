package service;

import model.TriageStatus;
import model.VitalRecord;

/**
 * ABSTRACTION / POLYMORPHISM: contract for any triage algorithm.
 * The controller depends only on this interface (Strategy pattern),
 * so algorithms can be swapped at runtime without touching other code.
 */
public interface HealthAnalyzer {
    TriageStatus evaluate(int bpm, int spo2, VitalRecord previousRecord);
    String getName();
}
