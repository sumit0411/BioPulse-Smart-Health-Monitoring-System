package service;

import model.TriageStatus;
import model.VitalRecord;

/**
 * Default implementation using the blueprint thresholds:
 *   CRITICAL : BPM > 130, BPM < 45 or SpO2 < 90
 *   ANOMALY  : |BPM - previous BPM| >= 35
 *   WARNING  : BPM > 100, BPM < 55 or SpO2 < 94
 * Thresholds are constructor parameters so subclasses can specialise them.
 */
public class PredictiveTriageEngine implements HealthAnalyzer {
    private final int critHigh, critLow, spo2Crit, warnHigh, warnLow, spo2Warn, jump;

    public PredictiveTriageEngine() {
        this(130, 45, 90, 100, 55, 94, 35);
    }

    protected PredictiveTriageEngine(int critHigh, int critLow, int spo2Crit,
                                     int warnHigh, int warnLow, int spo2Warn, int jump) {
        this.critHigh = critHigh; this.critLow = critLow; this.spo2Crit = spo2Crit;
        this.warnHigh = warnHigh; this.warnLow = warnLow; this.spo2Warn = spo2Warn;
        this.jump = jump;
    }

    @Override
    public TriageStatus evaluate(int bpm, int spo2, VitalRecord previousRecord) {
        if (bpm <= 0 || spo2 <= 0) return TriageStatus.NO_SIGNAL;

        if (bpm > critHigh || bpm < critLow || spo2 < spo2Crit) {
            return TriageStatus.CRITICAL_EMERGENCY;
        }
        if (previousRecord != null && previousRecord.getStatus() != TriageStatus.NO_SIGNAL
                && previousRecord.getBpm() > 0
                && Math.abs(bpm - previousRecord.getBpm()) >= jump) {
            return TriageStatus.WARNING_ANOMALY;
        }
        if (bpm > warnHigh || bpm < warnLow || spo2 < spo2Warn) {
            return TriageStatus.WARNING;
        }
        return TriageStatus.NORMAL;
    }

    @Override
    public String getName() { return "Standard (blueprint thresholds)"; }
}
