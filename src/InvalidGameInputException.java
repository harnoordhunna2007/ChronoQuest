/** 08-12-2026: Custom checked exception for invalid or empty challenge answers. */
/** Custom checked exception used to reject empty challenge answers. */
public class InvalidGameInputException extends Exception {
    private static final long serialVersionUID = 1L;
    public InvalidGameInputException(String message) { super(message); }
}
