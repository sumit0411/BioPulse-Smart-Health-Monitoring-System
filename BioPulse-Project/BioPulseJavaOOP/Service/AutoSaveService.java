package service;

import exception.StorageException;
import model.PatientUser;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MULTITHREADING (scheduled worker thread):
 * Resolves the "responsiveness vs durability" trade-off. Instead of writing the file
 * for every 2-second packet, readings only set a dirty flag; this worker persists
 * the state every N seconds (and once more on shutdown).
 */
public class AutoSaveService {
    private final PatientUser patient;
    private final ReportStorageService storage;
    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "BioPulse-AutoSave");
        t.setDaemon(true);
        return t;
    });

    public AutoSaveService(PatientUser patient, ReportStorageService storage) {
        this.patient = patient;
        this.storage = storage;
    }

    public void start(int periodSeconds) {
        scheduler.scheduleWithFixedDelay(this::saveNowQuietly, periodSeconds, periodSeconds, TimeUnit.SECONDS);
    }

    public void markDirty() { dirty.set(true); }

    public void saveNow() throws StorageException {
        if (dirty.getAndSet(false)) {
            try {
                storage.savePatientState(patient);
            } catch (StorageException e) {
                dirty.set(true); // retry on next cycle
                throw e;
            }
        }
    }

    private void saveNowQuietly() {
        try { saveNow(); }
        catch (StorageException e) { System.err.println("[AUTOSAVE] " + e.getMessage()); }
    }

    public void stop() {
        scheduler.shutdown();
        saveNowQuietly();
    }
}
