package network;

/** Callbacks from the network layer. */
public interface ConnectionListener {
    void onConnectionChanged(int connectedDevices, String remote, boolean connected);
    void onServerError(String message);
}
