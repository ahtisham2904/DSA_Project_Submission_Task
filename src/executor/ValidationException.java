package executor;

public class ValidationException extends RuntimeException {

    private final String hint;

    public ValidationException(String message) {
        super(message);
        this.hint = null;
    }

    public ValidationException(String message, String hint) {
        super(message);
        this.hint = hint;
    }

    public boolean hasHint() { return hint != null; }
    public String  getHint() { return hint; }
}