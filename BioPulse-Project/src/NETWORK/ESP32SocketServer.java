package network;

import model.PatientUser;
import model.VitalRecord;
import service.HealthAnalyzer;
import service.ReportStorageService;

import java.io.*;
import java.net.*;

/**
 * Multithreaded TCP Socket Server:
 * Bridges ESP32 C++ hardware with Java OOP domain objects on Port 5000.
 */
public class ESP32SocketServer extends Thread {
    private final int port;
    private final PatientUser patient;
    private final HealthAnalyzer analyzer;
    private final ReportStorageService storage;
    private volatile boolean running = true;
    private volatile boolean esp32Connected = false;
    private ServerSocket serverSocket;

    public ESP32SocketServer(int port, PatientUser patient, HealthAnalyzer analyzer, ReportStorageService storage) {
        this.port = port;
        this.patient = patient;
        this.analyzer = analyzer;
        this.storage = storage;
        setDaemon(true);
    }

    public boolean isEsp32Connected() {
        return esp32Connected;
    }

    public void shutdown() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {}
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            while (running) {
                try (Socket client = serverSocket.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                     PrintWriter out = new PrintWriter(client.getOutputStream(), true)) {

                    esp32Connected = true;
                    System.out.println("
[HARDWARE CONNECTED] ESP32 IP: " + client.getInetAddress().getHostAddress());

                    String packet;
                    while (running && (packet = in.readLine()) != null) {
                        handleIncomingPacket(packet.trim(), out);
                    }
                } catch (IOException e) {
                    esp32Connected = false;
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("[SERVER ERROR] Port " + port + " unavailable: " + e.getMessage());
            }
        }
    }

    private void handleIncomingPacket(String packet, PrintWriter out) {
        try {
            if (packet.startsWith("BPM:") && packet.contains(",SPO2:")) {
                String[] tokens = packet.split(",");
                int bpm = Integer.parseInt(tokens[0].split(":")[1]);
                int spo2 = Integer.parseInt(tokens[1].split(":")[1]);

                VitalRecord prev = patient.getLatestRecord();
                String status = analyzer.evaluate(bpm, spo2, prev);
                VitalRecord current = new VitalRecord(bpm, spo2, status);
                patient.addVitalRecord(current);
                storage.savePatientState(patient);

                if ("CRITICAL_EMERGENCY".equals(status)) {
                    out.println("ALERT_ON");
                    java.awt.Toolkit.getDefaultToolkit().beep();
                    System.out.println("
[!!! SOS CRITICAL ALERT !!!] " + current +
                            " -> Notifying Guardian: " + patient.getGuardianName() + " (" + patient.getGuardianPhone() + ")");
                } else {
                    out.println("ALERT_OFF");
                }
            }
        } catch (Exception ignored) {
            // Malformed packets are safely ignored
        }
    }
}
