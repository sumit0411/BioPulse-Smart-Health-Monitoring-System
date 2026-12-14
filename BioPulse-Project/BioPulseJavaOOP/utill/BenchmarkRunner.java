package util;

import controller.BioPulseController;
import model.*;
import model.VitalRecord.Source;
import service.PredictiveTriageEngine;
import service.ReportStorageService;

import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * EP3 evidence generator: measures the design decisions discussed in the report.
 *   java -cp bin ui.BioPulseApp --benchmark
 */
public final class BenchmarkRunner {
    private BenchmarkRunner() {}

    public static void runAll() {
        StringBuilder out = new StringBuilder();
        out.append("BIOPULSE BENCHMARK RESULTS\n==========================\n");
        out.append("JVM: ").append(System.getProperty("java.version"))
           .append(" | CPUs: ").append(Runtime.getRuntime().availableProcessors()).append("\n\n");
        try {
            out.append(triageThroughput());
            out.append(concurrencySafety());
            out.append(serializationScaling());
            out.append(writePerPacketVsAutosave());
            out.append(socketLatency());
        } catch (Exception e) {
            out.append("Benchmark error: ").append(e).append("\n");
        }
        System.out.println(out);
        try { Files.write(Paths.get("benchmark_results.txt"), out.toString().getBytes("UTF-8")); }
        catch (IOException ignored) {}
    }

    private static String triageThroughput() {
        PredictiveTriageEngine e = new PredictiveTriageEngine();
        VitalRecord prev = new VitalRecord(75, 98, TriageStatus.NORMAL, Source.LIVE);
        int n = 2_000_000; int sink = 0;
        for (int i = 0; i < 200_000; i++) sink += e.evaluate(60 + i % 100, 90 + i % 10, prev).ordinal(); // warm-up
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) sink += e.evaluate(60 + i % 100, 90 + i % 10, prev).ordinal();
        double ms = (System.nanoTime() - t0) / 1e6;
        return String.format("[1] Triage engine throughput%n    %,d evaluations in %.1f ms -> %.0f ns per evaluation (checksum %d)%n%n",
                n, ms, ms * 1e6 / n, sink);
    }

    private static String concurrencySafety() throws Exception {
        Guardian g = new Guardian("G-1", "Guardian", 40, "+8801700000000", "Guardian");
        PatientUser p = new PatientUser("T-1", "Test", 30, g);
        int threads = 8, per = 5_000;
        ExecutorService ex = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> fs = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            fs.add(ex.submit(() -> {
                go.await();
                for (int i = 0; i < per; i++) p.addVitalRecord(new VitalRecord(70, 98, TriageStatus.NORMAL, Source.LIVE));
                return null;
            }));
        }
        long t0 = System.nanoTime();
        go.countDown();
        for (Future<?> f : fs) f.get();
        double ms = (System.nanoTime() - t0) / 1e6;
        ex.shutdown();
        boolean ok = p.getTotalRecorded() == (long) threads * per;
        return String.format("[2] Thread-safety of PatientUser (synchronized)%n    %d threads x %,d records = %,d expected, %,d counted -> %s (%.1f ms)%n    History cap holds: %,d <= %,d%n%n",
                threads, per, (long) threads * per, p.getTotalRecorded(), ok ? "NO LOST UPDATES" : "RACE DETECTED",
                ms, p.getHistorySize(), PatientUser.MAX_HISTORY);
    }

    private static PatientUser filled(int n) {
        Guardian g = new Guardian("G-1", "Guardian", 40, "+8801700000000", "Guardian");
        PatientUser p = new PatientUser("T-1", "Test", 30, g);
        for (int i = 0; i < n; i++) p.addVitalRecord(new VitalRecord(60 + i % 40, 95 + i % 5, TriageStatus.NORMAL, Source.LIVE));
        return p;
    }

    private static String serializationScaling() throws Exception {
        Path dir = Files.createTempDirectory("bp_bench");
        ReportStorageService s = new ReportStorageService(dir);
        StringBuilder sb = new StringBuilder("[3] Serialization scaling (save / load / CSV export)\n");
        sb.append(String.format("    %-9s %-10s %-10s %-10s %-10s%n", "records", "save ms", "load ms", "csv ms", "file KB"));
        for (int n : new int[]{100, 1_000, 5_000, 10_000}) {
            PatientUser p = filled(n);
            s.savePatientState(p); // warm
            long t0 = System.nanoTime(); s.savePatientState(p); double save = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime(); s.loadPatientState(); double load = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime(); s.exportToCsv(p, dir.resolve("r" + n + ".csv")); double csv = (System.nanoTime() - t0) / 1e6;
            long kb = Files.size(dir.resolve("patient_state.ser")) / 1024;
            sb.append(String.format("    %-9d %-10.2f %-10.2f %-10.2f %-10d%n", n, save, load, csv, kb));
        }
        return sb.append("\n").toString();
    }

    private static String writePerPacketVsAutosave() throws Exception {
        Path dir = Files.createTempDirectory("bp_bench2");
        ReportStorageService s = new ReportStorageService(dir);
        PatientUser p = filled(1_000);
        int packets = 150; // = 5 minutes of 2-second packets
        s.savePatientState(p);
        long t0 = System.nanoTime();
        for (int i = 0; i < packets; i++) {
            p.addVitalRecord(new VitalRecord(75, 98, TriageStatus.NORMAL, Source.LIVE));
            s.savePatientState(p);
        }
        double perPacket = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime();
        for (int i = 0; i < packets; i++) p.addVitalRecord(new VitalRecord(75, 98, TriageStatus.NORMAL, Source.LIVE));
        s.savePatientState(p); // one batched save (what AutoSaveService does every 10 s)
        double batched = (System.nanoTime() - t0) / 1e6;
        return String.format("[4] Design alternative: save-per-packet vs auto-save (%d packets, 1,000-record history)%n    Save on every packet : %.1f ms of I/O work%n    Batched auto-save    : %.1f ms of I/O work (%.0fx less)%n%n",
                packets, perPacket, batched, perPacket / Math.max(batched, 0.001));
    }

    private static String socketLatency() throws Exception {
        Path dir = Files.createTempDirectory("bp_bench3");
        int port = 5055;
        BioPulseController c = new BioPulseController(port, new ReportStorageService(dir));
        c.start();
        Socket sock = null;
        for (int i = 0; i < 50 && sock == null; i++) {
            try { sock = new Socket("127.0.0.1", port); } catch (IOException e) { Thread.sleep(50); }
        }
        if (sock == null) { c.shutdown(); return "[5] Socket latency: could not connect\n"; }
        int n = 500;
        long[] lat = new long[n];
        try (Socket s = sock;
             PrintWriter w = new PrintWriter(s.getOutputStream(), true);
             BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
            for (int i = 0; i < 20; i++) { w.println("BPM:75,SPO2:98"); r.readLine(); }
            for (int i = 0; i < n; i++) {
                long t0 = System.nanoTime();
                w.println("BPM:" + (70 + i % 20) + ",SPO2:98");
                r.readLine();
                lat[i] = System.nanoTime() - t0;
            }
        }
        java.util.Arrays.sort(lat);
        double avg = 0; for (long l : lat) avg += l; avg /= n * 1e6;
        double p95 = lat[(int) (n * 0.95)] / 1e6, max = lat[n - 1] / 1e6;
        long stored = c.getPatient().getTotalRecorded();
        c.shutdown();
        return String.format("[5] TCP round-trip (packet -> triage -> store -> reply), loopback, %d packets%n    avg %.3f ms | p95 %.3f ms | max %.3f ms | stored %d records%n    (ESP32 sends one packet per 2000 ms, so server load is < 0.1%% of capacity)%n%n",
                n, avg, p95, max, stored);
    }
}
