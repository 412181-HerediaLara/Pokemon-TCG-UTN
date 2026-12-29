package ar.edu.utn.frc.tup.piii.utils.constants;

/**
 * Game constants and configuration values
 * Constants: DECK_SIZE, MAX_BENCH_SIZE, MAX_CARD_COPIES, TURN_TIMEOUT_SECONDS, etc.
 */
public final class GameConstants {
    private GameConstants() {
        throw new UnsupportedOperationException();
    }

    // =========================================================================
    // REGLAS DEL MAZO Y MANO
    // =========================================================================

    /** REGLA: Tamaño reglamentario del mazo de juego */
    public static final int DECK_SIZE = 60;

    /** REGLA: Cantidad de cartas otorgadas en la mano inicial */
    public static final int INITIAL_HAND_SIZE = 7;

    /** REGLA: Cantidad de cartas de premio colocadas al inicio de la partida */
    public static final int PRIZE_CARDS_COUNT = 6;

    /** REGLA: Límite máximo de copias idénticas permitidas por cada carta en el mazo */
    public static final int MAX_COPIES_PER_CARD = 4;

    // =========================================================================
    // REGLAS DEL TABLERO
    // =========================================================================

    /** REGLA: Capacidad máxima de la banca del jugador */
    public static final int MAX_BENCH_SIZE = 5;

    /** REGLA: Límite de cartas de energía que se pueden unir de la mano por turno */
    public static final int MAX_ENERGY_PER_TURN = 1;

    /** REGLA: Límite de cartas de partidario (Supporter) que se pueden jugar por turno */
    public static final int MAX_SUPPORTER_PER_TURN = 1;

    // =========================================================================
    // MECÁNICAS DE TIEMPO
    // =========================================================================

    /** CONFIG: Tiempo límite en segundos para la resolución de un turno */
    public static final long TURN_TIMEOUT_SECONDS = 120L;

    // =========================================================================
    // MECÁNICAS DE DAÑO Y ESTADOS
    // =========================================================================

    /** REGLA: Cantidad de daño numérico equivalente a un (1) contador de daño */
    public static final int DAMAGE_PER_COUNTER = 10;

    /** REGLA: Daño autoinfligido que recibe un Pokémon si falla el ataque por confusión */
    public static final int CONFUSION_SELF_DAMAGE = 30;

    // =========================================================================
    // MULLIGAN
    // =========================================================================

    /** REGLA: Cartas extra que el oponente puede robar por cada Mulligan del rival */
    public static final int MULLIGAN_EXTRA_CARDS = 1;

    // =========================================================================
    // PROPIEDADES DE TARJETAS
    // =========================================================================

    /** SEMÁNTICA: Identificador del estado evolutivo inicial de un Pokémon */
    public static final String BASIC_STAGE = "BASIC";
}
