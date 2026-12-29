package ar.edu.utn.frc.tup.piii.domains.enums;

/**
 * GAME_SPEC.md REGLA-02 — Victory conditions.
 * PRIZE_OUT: All 6 prize cards drawn (attacker wins).
 * BENCH_OUT: Active Pokémon knocked out with no bench replacement.
 * DECK_OUT: Player must draw from an empty deck.
 * TIMEOUT: Turn timer expired without action (active player loses).
 * CONCEDE: Player voluntarily forfeits the match.
 */
public enum VictoryType {
    PRIZE_OUT,
    BENCH_OUT,
    DECK_OUT,
    TIMEOUT,
    CONCEDE
}
