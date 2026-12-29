package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * Base exception for game-related errors
 */
public class GameException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public GameException() {
        super();
    }

    public GameException(String message) {
        super(message);
    }

    public GameException(String message, Throwable cause) {
        super(message, cause);
    }
}
