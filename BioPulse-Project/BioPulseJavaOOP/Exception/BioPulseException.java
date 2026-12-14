package exception;

/** Root of the application's CHECKED exception hierarchy. */
public class BioPulseException extends Exception {
    private static final long serialVersionUID = 1L;
    public BioPulseException(String message) { super(message); }
    public BioPulseException(String message, Throwable cause) { super(message, cause); }
}
