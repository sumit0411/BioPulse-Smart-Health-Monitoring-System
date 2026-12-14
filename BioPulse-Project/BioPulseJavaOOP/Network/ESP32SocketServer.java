package network;

import java.io.*;
import java.net.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MULTITHREADED TCP SERVER:
 *  - this Thread runs the accept() loop on the given port
 *  - each connected device is served by a ClientSession (Runnable) from a fixed thread pool
 *  - a read timeout detects silently-dead Wi-Fi links (ESP32 sends every ~2 s)
 *  - packets that arrive < BURST_GAP_MS apart are flagged as an offline-buffer flush
 */
public class ESP32SocketServer extends Thread {
    private static final int MAX_CLIENTS = 4;
    private static final int CLIENT_TIMEOUT_MS = 15_000;
    private static final long BURST_GAP_MS = 500;

    private final int port;
    private final PacketHandler handler;
    private final ConnectionListener listener;
    private final ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTS);
    private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();
    private volatile boolean running = true;
    private volatile ServerSocket serverSocket;

    public ESP32SocketServer(int port, PacketHandler handler, ConnectionListener listener) {
        super("BioPulse-ESP32-Server");
        this.port = port;
        this.handler = handler;
        this.listener = listener;
        setDaemon(true);
    }

    public int getPort() { return port; }
    public int getConnectedCount() { return sessions.size(); }
    public boolean isConnected() { return !sessions.isEmpty(); }

    @Override
    public void run() {
        try (ServerSocket ss = new ServerSocket(port)) {
            serverSocket = ss;
            while (running) {
                Socket client = ss.accept();
                pool.execute(new ClientSession(client));
            }
        } catch (IOException e) {
            if (running) listener.onServerError("Port " + port + " unavailable: " + e.getMessage());
        } finally {
            pool.shutdownNow();
        }
    }

    /** Send a command line (e.g. ALERT_ON) to every connected device. */
    public int broadcast(String line) {
        int n = 0;
        for (ClientSession s : sessions) { if (s.send(line)) n++; }
        return n;
    }

    public void shutdown() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) {}
        for (ClientSession s : sessions) s.close();
        pool.shutdownNow();
    }

    /** One connected device. */
    private final class ClientSession implements Runnable {
        private final Socket socket;
        private PrintWriter out;
        private final String remote;

        ClientSession(Socket socket) {
            this.socket = socket;
            this.remote = socket.getInetAddress().getHostAddress();
        }

        boolean send(String line) {
            PrintWriter w = out;
            if (w == null) return false;
            synchronized (this) {
                w.println(line);
                return !w.checkError();
            }
        }

        void close() { try { socket.close(); } catch (IOException ignored) {} }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
                this.out = writer;
                socket.setSoTimeout(CLIENT_TIMEOUT_MS);
                sessions.add(this);
                listener.onConnectionChanged(sessions.size(), remote, true);

                long last = 0;
                String packet;
                while (running && (packet = in.readLine()) != null) {
                    long now = System.currentTimeMillis();
                    boolean burst = last != 0 && (now - last) < BURST_GAP_MS;
                    last = now;
                    String reply = handler.handlePacket(packet.trim(), burst, remote);
                    if (reply != null) send(reply);
                }
            } catch (SocketTimeoutException e) {
                listener.onServerError("Device " + remote + " timed out (no data for "
                        + CLIENT_TIMEOUT_MS / 1000 + " s)");
            } catch (IOException e) {
                // connection reset - handled in finally
            } finally {
                out = null;
                sessions.remove(this);
                close();
                listener.onConnectionChanged(sessions.size(), remote, false);
            }
        }
    }
}
