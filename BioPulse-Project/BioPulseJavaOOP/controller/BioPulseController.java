package controller;

import event.VitalsListener;
import exception.*;
import model.*;
import model.VitalRecord.Source;
import network.ConnectionListener;
import network.ESP32SocketServer;
import network.PacketHandler;
import service.*;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * MVC - CONTROLLER. The only class the views talk to.
 * Coordinates model (PatientUser), services (analyzer, storage, auto-save) and the
 * network layer, and notifies views through the Observer interface VitalsListener.
 */
public class BioPulseController implements PacketHandler, ConnectionListener {
    public static final int MAX_BPM = 300;
    public static final int AUTOSAVE_SECONDS = 10;

    private final int port;
    private final ReportStorageService storage;
    private final PatientUser patient;
    private final AutoSaveService autoSave;
    private final List<VitalsListener> listeners = new CopyOnWriteArrayList<>();
    private volatile HealthAnalyzer analyzer;
    private volatile AnalyzerType analyzerType = AnalyzerType.STANDARD;
    private volatile int connectedDevices = 0;
    private ESP32SocketServer server;

    public BioPulseController(int port, ReportStorageService storage) {
        this.port = port;
        this.storage = storage;
        this.patient = loadOrCreatePatient();
        this.analyzer = analyzerType.create(patient.getAge());
        this.autoSave = new AutoSaveService(patient, storage);
    }

    private PatientUser loadOrCreatePatient() {
        try {
            PatientUser saved = storage.loadPatientState();
            if (saved != null) return saved;
        } catch (StorageException e) {
            System.err.println("[STORAGE WARN] Starting with a fresh profile: " + e.getMessage());
        }
        Guardian g = new Guardian("G-101", "Dr. Rahman", 45, "+8801700000000", "Guardian");
        return new PatientUser("BP-101", "Tanvir Ahmed", 22, g);
    }

    // ---------- lifecycle ----------
    public void start() {
        server = new ESP32SocketServer(port, this, this);
        server.start();
        autoSave.start(AUTOSAVE_SECONDS);
        storage.appendEvent("System started, listening on port " + port);
    }

    public void shutdown() {
        if (server != null) server.shutdown();
        autoSave.markDirty();
        autoSave.stop();
        storage.appendEvent("System stopped");
    }

    // ---------- observers ----------
    public void addListener(VitalsListener l) { listeners.add(l); }
    public void removeListener(VitalsListener l) { listeners.remove(l); }
    private void notifyMessage(String m) { for (VitalsListener l : listeners) l.onMessage(m); }

    // ---------- accessors ----------
    public PatientUser getPatient() { return patient; }
    public int getPort() { return port; }
    public boolean isDeviceConnected() { return connectedDevices > 0; }
    public int getConnectedDevices() { return connectedDevices; }
    public HealthAnalyzer getAnalyzer() { return analyzer; }
    public AnalyzerType getAnalyzerType() { return analyzerType; }
    public ReportStorageService getStorage() { return storage; }
    public VitalStatistics getStatistics() { return new VitalStatistics(patient.getHistory()); }

    // ---------- use cases ----------
    /** Core use case: validate -> triage -> store -> notify. Used by sockets AND by manual simulation. */
    public VitalRecord recordReading(int bpm, int spo2, Source source) throws InvalidVitalsException {
        if (bpm < 0 || bpm > MAX_BPM) throw new InvalidVitalsException("BPM must be 0-" + MAX_BPM + " (got " + bpm + ")");
        if (spo2 < 0 || spo2 > 100) throw new InvalidVitalsException("SpO2 must be 0-100 (got " + spo2 + ")");

        VitalRecord record;
        synchronized (patient) { // evaluate(previous) + add must be one atomic step
            VitalRecord prev = patient.getLatestRecord();
            TriageStatus status = analyzer.evaluate(bpm, spo2, prev);
            if (source == Source.MANUAL_SOS) status = TriageStatus.CRITICAL_EMERGENCY;
            // collapse repeated "no finger / no pads" packets so history is not flooded
            if (status == TriageStatus.NO_SIGNAL && prev != null && prev.getStatus() == TriageStatus.NO_SIGNAL) {
                return prev;
            }
            record = new VitalRecord(bpm, spo2, status, source);
            patient.addVitalRecord(record);
        }
        autoSave.markDirty();

        if (record.getStatus() != TriageStatus.NORMAL) {
            storage.appendEvent(record.toString());
        }
        for (VitalsListener l : listeners) {
            l.onReading(record);
            if (record.getStatus().isEmergency()) l.onEmergency(record, patient);
        }
        return record;
    }

    /** Called by the socket thread for every line from the ESP32. */
    @Override
    public String handlePacket(String raw, boolean burst, String remote) {
        try {
            PacketParser.ParsedPacket p = PacketParser.parse(raw);
            Source src = p.isSos() ? Source.MANUAL_SOS : (burst ? Source.OFFLINE_SYNC : Source.LIVE);
            VitalRecord r = recordReading(p.getBpm(), p.getSpo2(), src);
            boolean alertDevice = r.getStatus().isEmergency() && src != Source.OFFLINE_SYNC;
            return alertDevice ? "ALERT_ON" : "ALERT_OFF";
        } catch (BioPulseException e) {
            notifyMessage("Rejected packet from " + remote + ": " + e.getMessage());
            storage.appendEvent("Rejected packet from " + remote + ": " + e.getMessage());
            return "ERROR";
        }
    }

    @Override
    public void onConnectionChanged(int count, String remote, boolean connected) {
        connectedDevices = count;
        String msg = "Device " + remote + (connected ? " connected" : " disconnected");
        storage.appendEvent(msg);
        notifyMessage(msg);
        for (VitalsListener l : listeners) l.onConnectionChanged(count);
    }

    @Override
    public void onServerError(String message) {
        storage.appendEvent("NETWORK: " + message);
        notifyMessage("[NETWORK] " + message);
    }

    /** Sends ALERT_ON to all connected devices (hardware self-test from the GUI). */
    public int sendAlertToDevices() {
        return server == null ? 0 : server.broadcast("ALERT_ON");
    }

    public void setAnalyzerType(AnalyzerType type) {
        this.analyzerType = type;
        this.analyzer = type.create(patient.getAge());
        notifyMessage("Analyzer changed to: " + analyzer.getName());
    }

    public void updatePatientProfile(String name, int age, String gName, int gAge, String gPhone, String relation)
            throws InvalidProfileException {
        try {
            Guardian g = new Guardian(patient.getGuardian().getId(), gName, gAge, gPhone, relation);
            synchronized (patient) {
                patient.setName(name);
                patient.setAge(age);
                patient.setGuardian(g);
            }
        } catch (IllegalArgumentException e) {
            throw new InvalidProfileException(e.getMessage(), e);
        }
        this.analyzer = analyzerType.create(patient.getAge());
        autoSave.markDirty();
        notifyMessage("Profile updated: " + patient.getName());
    }

    public Path exportCsv(Path target) throws StorageException {
        Path p = storage.exportToCsv(patient, target);
        storage.appendEvent("CSV exported: " + p);
        return p;
    }

    public Path backupNow() throws StorageException {
        autoSave.markDirty();
        autoSave.saveNow();
        return storage.createBackup();
    }
}
