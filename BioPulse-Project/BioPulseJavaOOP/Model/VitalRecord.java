package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ENCAPSULATION: immutable snapshot of one biometric reading.
 * All fields are final, so a record can be shared safely between threads.
 */
public class VitalRecord implements Serializable {
    private static final long serialVersionUID = 2L;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Where the reading came from. */
    public enum Source { LIVE, OFFLINE_SYNC, SIMULATED, MANUAL_SOS }

    private final int bpm;
    private final int spo2;
    private final TriageStatus status;
    private final Source source;
    private final LocalDateTime timestamp;

    public VitalRecord(int bpm, int spo2, TriageStatus status, Source source) {
        this.bpm = bpm;
        this.spo2 = spo2;
        this.status = status;
        this.source = source;
        this.timestamp = LocalDateTime.now();
    }

    public int getBpm() { return bpm; }
    public int getSpo2() { return spo2; }
    public TriageStatus getStatus() { return status; }
    public Source getSource() { return source; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getTimestampText() { return timestamp.format(FMT); }

    public String toCsvRow() {
        return String.format("%s,%d,%d,%s,%s", getTimestampText(), bpm, spo2, status.name(), source.name());
    }

    @Override
    public String toString() {
        return String.format("[%s] HR: %3d BPM | SpO2: %3d%% | %s (%s)",
                getTimestampText(), bpm, spo2, status.getLabel(), source);
    }
}
