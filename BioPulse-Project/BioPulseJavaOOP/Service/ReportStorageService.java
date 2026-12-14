package service;

import exception.StorageException;
import model.PatientUser;
import model.VitalRecord;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * OBJECT-ORIENTED I/O:
 *  - binary object serialization (.ser) with atomic write (tmp file + move)
 *  - timestamped backups (last 10 kept)
 *  - Excel-compatible CSV export (UTF-8 with BOM)
 *  - append-only event log
 * All failures are converted to StorageException (custom checked exception).
 */
public class ReportStorageService {
    private static final int MAX_BACKUPS = 10;
    private final Path baseDir;
    private final Path stateFile;
    private final Path backupDir;
    private final Path reportDir;
    private final Path logFile;

    public ReportStorageService() { this(Paths.get("biopulse_data")); }

    public ReportStorageService(Path baseDir) {
        this.baseDir = baseDir;
        this.stateFile = baseDir.resolve("patient_state.ser");
        this.backupDir = baseDir.resolve("backups");
        this.reportDir = baseDir.resolve("reports");
        this.logFile = baseDir.resolve("events.log");
        try {
            Files.createDirectories(backupDir);
            Files.createDirectories(reportDir);
        } catch (IOException e) {
            System.err.println("[STORAGE] Cannot create data folders: " + e.getMessage());
        }
    }

    public Path getBaseDir() { return baseDir; }
    public Path getDefaultReportDir() { return reportDir; }

    public void savePatientState(PatientUser patient) throws StorageException {
        Path tmp = baseDir.resolve("patient_state.tmp");
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            oos.writeObject(patient);
        } catch (IOException e) {
            throw new StorageException("Could not serialize patient data: " + e.getMessage(), e);
        }
        try {
            try {
                Files.move(tmp, stateFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Could not replace state file: " + e.getMessage(), e);
        }
    }

    /** @return the saved patient or null when no (readable) state exists. */
    public PatientUser loadPatientState() throws StorageException {
        if (!Files.exists(stateFile)) return null;
        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(stateFile)))) {
            return (PatientUser) ois.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            throw new StorageException("Saved state is unreadable (" + e.getClass().getSimpleName()
                    + "): " + e.getMessage(), e);
        }
    }

    public Path createBackup() throws StorageException {
        if (!Files.exists(stateFile)) throw new StorageException("Nothing to back up yet", null);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path target = backupDir.resolve("backup_" + stamp + ".ser");
        try {
            Files.copy(stateFile, target, StandardCopyOption.REPLACE_EXISTING);
            pruneBackups();
            return target;
        } catch (IOException e) {
            throw new StorageException("Backup failed: " + e.getMessage(), e);
        }
    }

    private void pruneBackups() throws IOException {
        try (Stream<Path> s = Files.list(backupDir)) {
            List<Path> all = s.filter(p -> p.getFileName().toString().endsWith(".ser"))
                    .sorted().collect(Collectors.toList());
            for (int i = 0; i < all.size() - MAX_BACKUPS; i++) Files.deleteIfExists(all.get(i));
        }
    }

    public int countBackups() {
        try (Stream<Path> s = Files.list(backupDir)) {
            return (int) s.filter(p -> p.getFileName().toString().endsWith(".ser")).count();
        } catch (IOException e) { return 0; }
    }

    public Path exportToCsv(PatientUser patient, Path target) throws StorageException {
        List<VitalRecord> records = patient.getHistory();
        try {
            if (target.getParent() != null) Files.createDirectories(target.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
                w.write('\uFEFF'); // BOM so Excel opens UTF-8 correctly
                w.write("Patient," + patient.getName() + ",ID," + patient.getId());
                w.newLine();
                w.write("Timestamp,HeartRate_BPM,SpO2_Percent,TriageStatus,Source");
                w.newLine();
                for (VitalRecord r : records) { w.write(r.toCsvRow()); w.newLine(); }
            }
            return target.toAbsolutePath();
        } catch (IOException e) {
            throw new StorageException("CSV export failed: " + e.getMessage(), e);
        }
    }

    public Path defaultCsvPath(PatientUser patient) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return reportDir.resolve("BioPulse_Report_" + patient.getId() + "_" + stamp + ".csv");
    }

    /** Append-only log; failure is reported but never crashes the caller. */
    public synchronized void appendEvent(String line) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        try (BufferedWriter w = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(stamp + " | " + line);
            w.newLine();
        } catch (IOException e) {
            System.err.println("[LOG] Could not write event log: " + e.getMessage());
        }
    }

    public List<String> readRecentEvents(int max) {
        if (!Files.exists(logFile)) return Collections.emptyList();
        try {
            List<String> all = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            return new ArrayList<>(all.subList(Math.max(0, all.size() - max), all.size()));
        } catch (IOException e) { return Collections.emptyList(); }
    }
}
