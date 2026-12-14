package model;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * INHERITANCE (extends Person) + COMPOSITION (has-a Guardian, has-many VitalRecord).
 * All state-changing methods are synchronized because the socket thread writes
 * while the UI/auto-save threads read.
 * History is capped (ring-buffer behaviour) to bound memory and file size.
 */
public class PatientUser extends Person {
    private static final long serialVersionUID = 2L;
    public static final int MAX_HISTORY = 10_000;

    private Guardian guardian;
    private VitalRecord latestRecord;
    private long totalRecorded;
    private final ArrayDeque<VitalRecord> history = new ArrayDeque<>();

    public PatientUser(String id, String name, int age, Guardian guardian) {
        super(id, name, age);
        setGuardian(guardian);
    }

    public synchronized void addVitalRecord(VitalRecord record) {
        if (record == null) throw new IllegalArgumentException("record must not be null");
        latestRecord = record;
        history.addLast(record);
        totalRecorded++;
        if (history.size() > MAX_HISTORY) history.removeFirst();
    }

    public synchronized VitalRecord getLatestRecord() { return latestRecord; }

    /** Defensive copy - callers can never modify the internal history. */
    public synchronized List<VitalRecord> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    public synchronized int getHistorySize() { return history.size(); }
    public synchronized long getTotalRecorded() { return totalRecorded; }

    public synchronized Guardian getGuardian() { return guardian; }

    public synchronized void setGuardian(Guardian guardian) {
        if (guardian == null) throw new IllegalArgumentException("Guardian is required");
        this.guardian = guardian;
    }

    @Override public String getRole() { return "Patient"; }

    @Override
    public synchronized String getSummary() {
        return String.format("Patient: %s (ID: %s, Age: %d) | Guardian: %s",
                getName(), getId(), getAge(), guardian.getSummary());
    }

    /** Serialize under the same lock used by addVitalRecord() -> consistent snapshot. */
    private synchronized void writeObject(ObjectOutputStream out) throws IOException {
        out.defaultWriteObject();
    }
}
