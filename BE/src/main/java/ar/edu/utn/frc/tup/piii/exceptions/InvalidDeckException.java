package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * SPEC-RULES-001, SPEC-RULES-002, SPEC-RULES-003
 * Exception thrown when deck violates constraints
 */
public class InvalidDeckException extends GameException {
    private static final long serialVersionUID = 1L;

    public InvalidDeckException() {
        super();
    }

    public InvalidDeckException(String message) {
        super(message);
    }
}
