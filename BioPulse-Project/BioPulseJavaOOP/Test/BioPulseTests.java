package tests;

import controller.BioPulseController;
import exception.*;
import model.*;
import model.VitalRecord.Source;
import service.*;

import java.io.*;
import java.net.Socket;
import java.nio.file.*;

/**
 * Dependency-free test suite (no JUnit needed):
 *   java -cp bin tests.BioPulseTests
 */
public class BioPulseTests {
    private static int passed = 0, failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) { passed++; System.out.println("  PASS  " + name); }
        else      { failed++; System.out.println("  FAIL  " + name); }
    }

    private static boolean throwsPacket(String raw) {
        try { PacketParser.parse(raw); return false; } catch (InvalidPacketException e) { return true; }
    }

    public static void main(String[] args) throws Exception {
        PredictiveTriageEngine e = new PredictiveTriageEngine();
        VitalRecord prev = new VitalRecord(75, 98, TriageStatus.NORMAL, Source.LIVE);

        System.out.println("Triage engine");
        check("76/98 -> NORMAL", e.evaluate(76, 98, null) == TriageStatus.NORMAL);
        check("131 BPM -> CRITICAL", e.evaluate(131, 98, null) == TriageStatus.CRITICAL_EMERGENCY);
        check("130 BPM is not critical (boundary)", e.evaluate(130, 98, null) != TriageStatus.CRITICAL_EMERGENCY);
        check("44 BPM -> CRITICAL", e.evaluate(44, 98, null) == TriageStatus.CRITICAL_EMERGENCY);
        check("SpO2 89 -> CRITICAL", e.evaluate(76, 89, null) == TriageStatus.CRITICAL_EMERGENCY);
        check("SpO2 92 -> WARNING", e.evaluate(76, 92, null) == TriageStatus.WARNING);
        check("110 BPM -> WARNING", e.evaluate(110, 98, null) == TriageStatus.WARNING);
        check("75 -> 110 (delta 35) -> ANOMALY", e.evaluate(110, 98, prev) == TriageStatus.WARNING_ANOMALY);
        check("0 BPM -> NO_SIGNAL", e.evaluate(0, 0, null) == TriageStatus.NO_SIGNAL);
        check("Age-aware (70y): 125 BPM critical", new AgeAwareTriageEngine(70).evaluate(125, 98, null) == TriageStatus.CRITICAL_EMERGENCY);
        check("Standard: 125 BPM only warning", e.evaluate(125, 98, null) == TriageStatus.WARNING);
        check("Polymorphism via interface reference", ((HealthAnalyzer) new AgeAwareTriageEngine(8)).evaluate(140, 98, null) == TriageStatus.WARNING);

        System.out.println("Packet parser + custom exceptions");
        check("valid packet parsed", PacketParser.parse("BPM:85,SPO2:98").getBpm() == 85);
        check("SOS flag parsed", PacketParser.parse("BPM:160,SPO2:85,SOS:1").isSos());
        check("empty packet rejected", throwsPacket(""));
        check("missing SPO2 rejected", throwsPacket("BPM:85"));
        check("non-numeric rejected", throwsPacket("BPM:abc,SPO2:98"));
        check("garbage rejected", throwsPacket("hello"));

        System.out.println("Model validation");
        try { new Guardian("G", "X", 30, "abc", "Parent"); check("bad phone rejected", false); }
        catch (IllegalArgumentException ex) { check("bad phone rejected", true); }
        try { new PatientUser("P", "", 20, new Guardian("G", "X", 30, "+8801700000000", "Parent")); check("empty name rejected", false); }
        catch (IllegalArgumentException ex) { check("empty name rejected", true); }

        System.out.println("Controller + storage");
        Path dir = Files.createTempDirectory("bp_test");
        BioPulseController c = new BioPulseController(5056, new ReportStorageService(dir));
        c.start();
        try { c.recordReading(400, 98, Source.SIMULATED); check("BPM 400 rejected", false); }
        catch (InvalidVitalsException ex) { check("BPM 400 rejected", true); }
        try { c.recordReading(70, 101, Source.SIMULATED); check("SpO2 101 rejected", false); }
        catch (InvalidVitalsException ex) { check("SpO2 101 rejected", true); }
        VitalRecord r = c.recordReading(150, 98, Source.SIMULATED);
        check("simulated 150 BPM -> CRITICAL", r.getStatus().isEmergency());
        c.recordReading(0, 0, Source.LIVE);
        int before = c.getPatient().getHistorySize();
        c.recordReading(0, 0, Source.LIVE);
        check("repeated NO_SIGNAL collapsed", c.getPatient().getHistorySize() == before);

        System.out.println("TCP end-to-end");
        Socket s = null;
        for (int i = 0; i < 40 && s == null; i++) { try { s = new Socket("127.0.0.1", 5056); } catch (IOException ex) { Thread.sleep(50); } }
        check("server accepts connection", s != null);
        try (Socket sock = s; PrintWriter w = new PrintWriter(sock.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream()))) {
            w.println("BPM:76,SPO2:98");           check("normal -> ALERT_OFF", "ALERT_OFF".equals(in.readLine()));
            Thread.sleep(600);
            w.println("BPM:150,SPO2:98");          check("critical -> ALERT_ON", "ALERT_ON".equals(in.readLine()));
            Thread.sleep(600);
            w.println("BPM:xyz,SPO2:98");          check("malformed -> ERROR (server survives)", "ERROR".equals(in.readLine()));
            Thread.sleep(600);
            w.println("BPM:80,SPO2:97,SOS:1");     check("SOS flag -> ALERT_ON", "ALERT_ON".equals(in.readLine()));
            check("device counted as connected", c.isDeviceConnected());
        }
        Thread.sleep(300);
        check("disconnect detected", !c.isDeviceConnected());

        System.out.println("Persistence round-trip");
        c.backupNow();
        c.shutdown();
        long recorded = c.getPatient().getTotalRecorded();
        PatientUser loaded = new ReportStorageService(dir).loadPatientState();
        check("state reloaded from .ser", loaded != null && loaded.getTotalRecorded() == recorded);
        check("backup file created", new ReportStorageService(dir).countBackups() >= 1);
        Path csv = new ReportStorageService(dir).exportToCsv(loaded, dir.resolve("t.csv"));
        check("CSV exported with header", Files.readAllLines(csv).get(1).startsWith("Timestamp") || Files.readAllLines(csv).get(1).contains("Timestamp"));

        System.out.println("\nRESULT: " + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
