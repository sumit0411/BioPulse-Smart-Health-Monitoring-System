package ui;

import model.PatientUser;
import model.VitalRecord;
import network.ESP32SocketServer;
import service.HealthAnalyzer;
import service.PredictiveTriageEngine;
import service.ReportStorageService;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;
import java.util.Scanner;

/**
 * Entry Point & Pure Core Java Console Interface
 * Zero external dependencies — runs on any standard JDK.
 */
public class BioPulseApp {
    private static final int PORT = 5000;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        ReportStorageService storage = new ReportStorageService();
        HealthAnalyzer analyzer = new PredictiveTriageEngine();

        // Load saved patient profile or create a new one
        PatientUser patient = storage.loadPatientState();
        if (patient == null) {
            patient = new PatientUser("BP-101", "Tanvir Ahmed", 22, "Dr. Rahman (Guardian)", "+8801700000000");
        }

        // Start Multithreaded TCP Server for ESP32
        ESP32SocketServer server = new ESP32SocketServer(PORT, patient, analyzer, storage);
        server.start();

        printBanner(patient);

        while (true) {
            System.out.println("
--------------------------------------------------");
            System.out.println("ESP32 Link Status : " + (server.isEsp32Connected() ? "ONLINE (Receiving Live Data)" : "WAITING FOR ESP32..."));
            System.out.println("1. View Live Vitals (Heart Rate, SpO2 & Triage)");
            System.out.println("2. View Full Reading History");
            System.out.println("3. Simulate Sensor Reading (Test Without ESP32)");
            System.out.println("4. Export Health Report to CSV (Excel)");
            System.out.println("5. Exit");
            System.out.print("Choose Option [1-5]: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    VitalRecord latest = patient.getLatestRecord();
                    System.out.println("
=== LIVE VITALS SNAPSHOT ===");
                    if (latest == null) {
                        System.out.println("No data received yet. Place finger on MAX30102 or attach ECG pads.");
                    } else {
                        System.out.println("Heart Rate : " + latest.getBpm() + " BPM");
                        System.out.println("Oxygen     : " + latest.getSpo2() + " % SpO2");
                        System.out.println("Condition  : " + latest.getTriageStatus());
                        System.out.println("Timestamp  : " + latest.getTimestamp());
                    }
                    break;

                case "2":
                    List<VitalRecord> history = patient.getHistory();
                    System.out.println("
=== RECORDED HISTORY (" + history.size() + " entries) ===");
                    if (history.isEmpty()) {
                        System.out.println("History is empty.");
                    } else {
                        for (VitalRecord rec : history) {
                            System.out.println(rec);
                        }
                    }
                    break;

                case "3":
                    try {
                        System.out.print("Enter Simulated BPM (e.g. 76 or 145): ");
                        int bpm = Integer.parseInt(scanner.nextLine().trim());
                        System.out.print("Enter Simulated SpO2 (e.g. 98 or 87): ");
                        int spo2 = Integer.parseInt(scanner.nextLine().trim());

                        String status = analyzer.evaluate(bpm, spo2, patient.getLatestRecord());
                        VitalRecord simRecord = new VitalRecord(bpm, spo2, status);
                        patient.addVitalRecord(simRecord);
                        storage.savePatientState(patient);

                        System.out.println("Recorded -> " + simRecord);
                        if ("CRITICAL_EMERGENCY".equals(status)) {
                            java.awt.Toolkit.getDefaultToolkit().beep();
                            System.out.println("[SOS TRIGGERED] Emergency Alert sent to " + patient.getGuardianName());
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid input! Please enter numeric values.");
                    }
                    break;

                case "4":
                    try {
                        String path = storage.exportToCsv(patient, "BioPulse_Report_" + patient.getId() + ".csv");
                        System.out.println("[SUCCESS] CSV Report exported to: " + path);
                    } catch (IOException e) {
                        System.out.println("[ERROR] Export failed: " + e.getMessage());
                    }
                    break;

                case "5":
                    storage.savePatientState(patient);
                    server.shutdown();
                    System.out.println("All records saved. Exiting BioPulse...");
                    scanner.close();
                    System.exit(0);
                    break;

                default:
                    System.out.println("Please select a valid option (1-5).");
            }
        }
    }

    private static void printBanner(PatientUser patient) {
        System.out.println("==================================================");
        System.out.println("   BIOPULSE SMART HEALTH MONITOR (CORE JAVA OOP)  ");
        System.out.println("==================================================");
        System.out.println(patient.getSummary());
        try {
            System.out.println("Laptop IP Address : " + InetAddress.getLocalHost().getHostAddress() + " (Port: " + PORT + ")");
        } catch (Exception e) {
            System.out.println("Laptop Port       : " + PORT + " (Check IPv4 via 'ipconfig')");
        }
    }
}
