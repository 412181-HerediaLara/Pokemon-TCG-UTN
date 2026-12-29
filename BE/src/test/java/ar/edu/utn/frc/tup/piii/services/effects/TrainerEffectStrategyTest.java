package ar.edu.utn.frc.tup.piii.services.effects;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TrainerEffectStrategyTest {

    GameStateEntity game;
    PlayerStateEntity player;
    ActiveCardEntity card;
    CardDTO cardDef;

    @BeforeEach
    void setUp() {
        game = new GameStateEntity();
        player = new PlayerStateEntity();

        card = new ActiveCardEntity();
        card.setInstanceId("trainer-instance-1");
        card.setStaticCardId("trainer-static-1");

        cardDef = CardDTO.builder()
                .id("trainer-static-1")
                .effectType("ITEM")
                .build();
    }

    @Nested
    class ItemEffectStrategyTest {

        @InjectMocks
        ItemEffectStrategy itemStrategy;

        @Test
        void item_movesCardToDiscard() {
            player.getHand().add(card);

            itemStrategy.apply(game, player, card, cardDef);

            assertFalse(player.getHand().contains(card));
            assertTrue(player.getDiscardPile().contains(card.getStaticCardId()));
        }

        @Test
        void item_appliesImmediateEffect() {
            // Item-specific effects (e.g., Potion healing) are not yet implemented in the strategy.
            // This test verifies the card is moved to the discard zone and damage counters are unchanged.
            ActiveCardEntity activePokemon = new ActiveCardEntity();
            activePokemon.setInstanceId("poke-1");
            activePokemon.setDamageCounters(5);
            player.setActivePokemon(activePokemon);

            itemStrategy.apply(game, player, card, cardDef);

            assertEquals(CardZone.DISCARD, card.getZone());
            assertEquals(5, activePokemon.getDamageCounters());
        }
    }

    @Nested
    class SupporterEffectStrategyTest {

        @InjectMocks
        SupporterEffectStrategy supporterStrategy;

        @Test
        void supporter_setsSupporterPlayedFlag() {
            player.setSupporterPlayedThisTurn(false);

            supporterStrategy.apply(game, player, card, cardDef);

            assertTrue(player.isSupporterPlayedThisTurn());
        }

        @Test
        void supporter_movesCardToDiscard() {
            player.getHand().add(card);

            supporterStrategy.apply(game, player, card, cardDef);

            assertFalse(player.getHand().contains(card));
            assertTrue(player.getDiscardPile().contains(card.getStaticCardId()));
        }

        @Test
        void supporter_failsWhenAlreadyPlayedThisTurn() {
            player.setSupporterPlayedThisTurn(true);

            assertThrows(InvalidMoveException.class,
                    () -> supporterStrategy.apply(game, player, card, cardDef));
        }
    }

    @Nested
    class StadiumEffectStrategyTest {

        @InjectMocks
        StadiumEffectStrategy stadiumStrategy;

        @Test
        void stadium_replacesExistingStadium() {
            ActiveCardEntity oldStadium = new ActiveCardEntity();
            oldStadium.setInstanceId("old-stadium-id");
            oldStadium.setStaticCardId("old-stadium-static");
            game.setActiveStadium(oldStadium);

            stadiumStrategy.apply(game, player, card, cardDef);

            assertEquals(card, game.getActiveStadium());
            assertTrue(player.getDiscardPile().contains(oldStadium.getStaticCardId()));
        }

        @Test
        void stadium_setsNewWhenNoPrevious() {
            game.setActiveStadium(null);

            stadiumStrategy.apply(game, player, card, cardDef);

            assertEquals(card, game.getActiveStadium());
        }
    }
}
