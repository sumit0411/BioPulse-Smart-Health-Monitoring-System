package service;

import model.PatientUser;
import model.VitalRecord;

import java.io.*;
import java.util.List;

/**
 * File I/O & Object Serialization Service:
 * Handles persistent saving/loading of PatientUser objects and CSV export.
 */
public class ReportStorageService {
    private static final String STATE_FILE = "biopulse_patient_state.ser";

    public void savePatientState(PatientUser patient) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(STATE_FILE))) {
            oos.writeObject(patient);
        } catch (IOException e) {
            System.err.println("[STORAGE ERROR] Could not serialize patient data: " + e.getMessage());
        }
    }

    public PatientUser loadPatientState() {
        File file = new File(STATE_FILE);
        if (!file.exists()) return null;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (PatientUser) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[STORAGE WARN] Starting fresh profile: " + e.getMessage());
            return null;
        }
    }

    public String exportToCsv(PatientUser patient, String fileName) throws IOException {
        List<VitalRecord> records = patient.getHistory();
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println("Timestamp,HeartRate_BPM,SpO2_Percent,TriageStatus");
            for (VitalRecord r : records) {
                writer.println(r.toCsvRow());
            }
        }
        return new File(fileName).getAbsolutePath();
    }
}
