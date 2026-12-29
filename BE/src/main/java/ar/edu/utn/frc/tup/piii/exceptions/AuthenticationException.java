package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * SPEC-AUTH-002, SPEC-AUTH-003
 * Exception thrown when authentication fails
 */
public class AuthenticationException extends GameException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException() {
        super();
    }

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
