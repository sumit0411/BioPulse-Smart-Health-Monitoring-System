package exception;

/** Thrown when a reading is physiologically impossible (BPM > 300, SpO2 > 100 ...). */
public class InvalidVitalsException extends BioPulseException {
    private static final long serialVersionUID = 1L;
    public InvalidVitalsException(String message) { super(message); }
}
