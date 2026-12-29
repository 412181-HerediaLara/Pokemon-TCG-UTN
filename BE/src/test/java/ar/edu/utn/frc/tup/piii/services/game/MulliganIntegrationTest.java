package ar.edu.utn.frc.tup.piii.services.game;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for mulligan rules during game setup.
 *
 * Tests to implement:
 *
 * shouldGrantOpponentExtraCardOnSingleMulligan:
 *   - Create player1 deck with NO basic Pokémon (all non-basics) to force mulligan
 *   - Create player2 deck with at least 1 basic Pokémon
 *   - Join game → setup triggers → player1 must mulligan once
 *   - Verify player2 hand contains 8 cards (7 initial + 1 extra due to 1 mulligan)
 *   - Verify player1 eventually ends setup with a valid hand (basic drawn)
 *   - Verify mulligansReceived == 1 in player2's PlayerStateEntity
 *
 * shouldGrantMultipleExtraCardsOnMultipleMulligans:
 *   - Same setup but player1 deck has very few basics (near the end of shuffled deck)
 *   - Force setup multiple times by controlling deck order via seed
 *   - Verify player2 receives 1 card per mulligan up to MAX_MULLIGAN_ATTEMPTS
 *   - Verify mulligansReceived matches actual mulligan count
 *
 * shouldCapMulliganExtraCardsAtMaxAttempts:
 *   - Create player1 deck with exactly 0 basics to always mulligan
 *   - Verify that after MAX_MULLIGAN_ATTEMPTS, setup terminates regardless
 *   - Verify player2 receives exactly MAX_MULLIGAN_ATTEMPTS extra cards
 *   - Verify game transitions to ACTIVE_PLAY after cap reached
 *
 * shouldBroadcastMulliganCountInPlayerState:
 *   - After setup completes with mulligan, retrieve game state via getGameState()
 *   - Verify PlayerStateDTO.mulligansReceived matches the actual mulligan count
 *   - Verify the field is 0 for the player who did NOT receive extra cards (player1)
 *
 * shouldHandleSymmetricMulligans:
 *   - Both players have decks with no basics → both mulligan simultaneously
 *   - Verify both receive extra cards from each other's mulligans
 *   - Verify final hand sizes account for cross-mulligan extra draws
 */
@SpringBootTest
@Transactional
class MulliganIntegrationTest {

    @Test
    void shouldGrantOpponentExtraCardOnSingleMulligan() {
        // TODO: implement
    }

    @Test
    void shouldGrantMultipleExtraCardsOnMultipleMulligans() {
        // TODO: implement
    }

    @Test
    void shouldCapMulliganExtraCardsAtMaxAttempts() {
        // TODO: implement
    }

    @Test
    void shouldBroadcastMulliganCountInPlayerState() {
        // TODO: implement
    }

    @Test
    void shouldHandleSymmetricMulligans() {
        // TODO: implement
    }
}
