package service;

import exception.InvalidPacketException;

import java.util.HashMap;
import java.util.Map;

/**
 * Converts the ESP32 text protocol into a typed object.
 * Format : "BPM:85,SPO2:98"          (mandatory)
 * Optional: ",SOS:1"                  (manual SOS button held 3 s)
 * Unknown keys are ignored so the firmware can be extended later.
 */
public final class PacketParser {
    private PacketParser() {}

    public static final class ParsedPacket {
        private final int bpm, spo2;
        private final boolean sos;
        ParsedPacket(int bpm, int spo2, boolean sos) { this.bpm = bpm; this.spo2 = spo2; this.sos = sos; }
        public int getBpm() { return bpm; }
        public int getSpo2() { return spo2; }
        public boolean isSos() { return sos; }
    }

    public static ParsedPacket parse(String raw) throws InvalidPacketException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidPacketException("Empty packet", raw);
        }
        Map<String, String> fields = new HashMap<>();
        for (String token : raw.trim().split(",")) {
            String[] kv = token.split(":", 2);
            if (kv.length != 2) {
                throw new InvalidPacketException("Malformed field '" + token + "'", raw);
            }
            fields.put(kv[0].trim().toUpperCase(), kv[1].trim());
        }
        if (!fields.containsKey("BPM") || !fields.containsKey("SPO2")) {
            throw new InvalidPacketException("Missing BPM or SPO2 field", raw);
        }
        try {
            int bpm = Integer.parseInt(fields.get("BPM"));
            int spo2 = Integer.parseInt(fields.get("SPO2"));
            boolean sos = "1".equals(fields.get("SOS"));
            return new ParsedPacket(bpm, spo2, sos);
        } catch (NumberFormatException e) {
            throw new InvalidPacketException("Non-numeric value in packet", raw);
        }
    }
}
