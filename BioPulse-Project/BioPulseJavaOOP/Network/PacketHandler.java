package network;

/** Decouples the socket layer from business logic (Dependency Inversion). */
public interface PacketHandler {
    /**
     * @param packet raw text line from the device
     * @param burst  true when packets arrive back-to-back (offline buffer being flushed)
     * @param remote remote address, for logging
     * @return reply line sent back to the device (e.g. ALERT_ON / ALERT_OFF)
     */
    String handlePacket(String packet, boolean burst, String remote);
}
