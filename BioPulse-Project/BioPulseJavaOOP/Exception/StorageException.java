package exception;

/** Wraps low-level IOException / serialization problems with a meaningful message. */
public class StorageException extends BioPulseException {
    private static final long serialVersionUID = 1L;
    public StorageException(String message, Throwable cause) { super(message, cause); }
}
