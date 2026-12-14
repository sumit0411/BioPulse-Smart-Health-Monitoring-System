package exception;

/** Thrown when a TCP packet from the ESP32 is malformed (e.g. "BPM:abc"). */
public class InvalidPacketException extends BioPulseException {
    private static final long serialVersionUID = 1L;
    private final String rawPacket;
    public InvalidPacketException(String message, String rawPacket) {
        super(message);
        this.rawPacket = rawPacket;
    }
    public String getRawPacket() { return rawPacket; }
}
