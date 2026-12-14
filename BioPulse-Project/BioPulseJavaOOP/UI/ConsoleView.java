package ui;

import controller.BioPulseController;
import event.VitalsListener;
import exception.BioPulseException;
import model.PatientUser;
import model.VitalRecord;

import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/** Text-mode VIEW (used with --console or on machines without a display). */
public class ConsoleView implements VitalsListener {
    private final BioPulseController controller;

    public ConsoleView(BioPulseController controller) {
        this.controller = controller;
        controller.addListener(this);
    }

    @Override public void onEmergency(VitalRecord r, PatientUser p) {
        java.awt.Toolkit.getDefaultToolkit().beep();
        System.out.println("\n[!!! SOS CRITICAL ALERT !!!] " + r + " -> Notifying "
                + p.getGuardian().getName() + " (" + p.getGuardian().getPhone() + ")");
    }
    @Override public void onMessage(String m) { System.out.println("\n[INFO] " + m); }

    public void run() {
        Scanner sc = new Scanner(System.in);
        PatientUser patient = controller.getPatient();
        System.out.println("==================================================");
        System.out.println("   BIOPULSE SMART HEALTH MONITOR (CORE JAVA OOP)  ");
        System.out.println("==================================================");
        System.out.println(patient.getSummary());
        System.out.println("Listening on TCP port " + controller.getPort());

        while (true) {
            System.out.println("\n--------------------------------------------------");
            System.out.println("ESP32 Link : " + (controller.isDeviceConnected() ? "ONLINE" : "WAITING FOR ESP32..."));
            System.out.println("1. Live vitals   2. History   3. Simulate reading   4. Statistics");
            System.out.println("5. Export CSV    6. Backup now   7. Exit");
            System.out.print("Choose [1-7]: ");
            if (!sc.hasNextLine()) { controller.shutdown(); return; }
            String c = sc.nextLine().trim();
            try {
                switch (c) {
                    case "1": {
                        VitalRecord r = patient.getLatestRecord();
                        System.out.println(r == null ? "No data received yet." : r.toString());
                        break;
                    }
                    case "2": {
                        List<VitalRecord> h = patient.getHistory();
                        System.out.println("History (" + h.size() + " entries)");
                        for (VitalRecord r : h) System.out.println(r);
                        break;
                    }
                    case "3": {
                        System.out.print("BPM: ");  int bpm = Integer.parseInt(sc.nextLine().trim());
                        System.out.print("SpO2: "); int spo2 = Integer.parseInt(sc.nextLine().trim());
                        System.out.println("Recorded -> " + controller.recordReading(bpm, spo2, VitalRecord.Source.SIMULATED));
                        break;
                    }
                    case "4": System.out.println(controller.getStatistics().toReportString()); break;
                    case "5": {
                        Path p = controller.exportCsv(controller.getStorage().defaultCsvPath(patient));
                        System.out.println("CSV exported to: " + p);
                        break;
                    }
                    case "6": System.out.println("Backup created: " + controller.backupNow()); break;
                    case "7":
                        controller.shutdown();
                        System.out.println("All records saved. Goodbye.");
                        return;
                    default: System.out.println("Please choose 1-7.");
                }
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter whole numbers only.");
            } catch (BioPulseException e) {
                System.out.println("[ERROR] " + e.getMessage());
            }
        }
    }
}
