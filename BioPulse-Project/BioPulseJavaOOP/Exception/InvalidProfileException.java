package exception;

/** Thrown when patient/guardian profile data fails validation. */
public class InvalidProfileException extends BioPulseException {
    private static final long serialVersionUID = 1L;
    public InvalidProfileException(String message, Throwable cause) { super(message, cause); }
}
