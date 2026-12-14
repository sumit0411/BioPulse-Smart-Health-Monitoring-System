package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Encapsulated immutable biometric reading snapshot.
 */
public class VitalRecord implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int bpm;
    private final int spo2;
    private final String triageStatus;
    private final String timestamp;

    public VitalRecord(int bpm, int spo2, String triageStatus) {
        this.bpm = bpm;
        this.spo2 = spo2;
        this.triageStatus = triageStatus;
        this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public int getBpm() { return bpm; }
    public int getSpo2() { return spo2; }
    public String getTriageStatus() { return triageStatus; }
    public String getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("[%s] HR: %3d BPM | SpO2: %3d%% | Status: %s", timestamp, bpm, spo2, triageStatus);
    }

    public String toCsvRow() {
        return String.format("%s,%d,%d,%s", timestamp, bpm, spo2, triageStatus);
    }
}
