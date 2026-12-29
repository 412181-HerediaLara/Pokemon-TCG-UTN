package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * SPEC-SECURITY-002
 * Exception thrown when move violates game rules
 */
public class InvalidMoveException extends GameException {
    private static final long serialVersionUID = 1L;

    public InvalidMoveException() {
        super();
    }

    public InvalidMoveException(String message) {
        super(message);
    }
}
