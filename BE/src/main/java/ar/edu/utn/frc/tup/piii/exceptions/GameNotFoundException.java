package ar.edu.utn.frc.tup.piii.exceptions;

/**
 * SPEC-GAME-002
 * Exception thrown when game is not found
 */
public class GameNotFoundException extends GameException {
    private static final long serialVersionUID = 1L;

    public GameNotFoundException() {
        super();
    }

    public GameNotFoundException(String message) {
        super(message);
    }
}
