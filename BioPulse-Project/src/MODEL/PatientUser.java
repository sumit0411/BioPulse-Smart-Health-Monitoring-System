package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Inheritance & Composition:
 * Inherits Person and maintains a thread-safe history of VitalRecord objects.
 */
public class PatientUser extends Person {
    private static final long serialVersionUID = 1L;
    private String guardianName;
    private String guardianPhone;
    private VitalRecord latestRecord;
    private final List<VitalRecord> history;

    public PatientUser(String id, String name, int age, String guardianName, String guardianPhone) {
        super(id, name, age);
        this.guardianName = guardianName;
        this.guardianPhone = guardianPhone;
        this.history = new ArrayList<>();
    }

    public synchronized void addVitalRecord(VitalRecord record) {
        this.latestRecord = record;
        this.history.add(record);
    }

    public synchronized VitalRecord getLatestRecord() {
        return latestRecord;
    }

    public synchronized List<VitalRecord> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    public String getGuardianName() { return guardianName; }
    public String getGuardianPhone() { return guardianPhone; }

    @Override
    public String getSummary() {
        return String.format("Patient: %s (ID: %s, Age: %d) | Guardian: %s (%s)",
                getName(), getId(), getAge(), guardianName, guardianPhone);
    }
}
