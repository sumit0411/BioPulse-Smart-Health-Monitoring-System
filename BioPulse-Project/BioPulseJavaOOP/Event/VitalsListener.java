package event;

import model.PatientUser;
import model.VitalRecord;

/**
 * OBSERVER PATTERN: views (GUI, console) subscribe to the controller.
 * Default methods let a view override only what it needs.
 * NOTE: callbacks arrive on background threads - Swing views must use invokeLater.
 */
public interface VitalsListener {
    default void onReading(VitalRecord record) {}
    default void onEmergency(VitalRecord record, PatientUser patient) {}
    default void onConnectionChanged(int connectedDevices) {}
    default void onMessage(String message) {}
}
