package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.dtos.common.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.effects.TrainerEffectRegistry;
import ar.edu.utn.frc.tup.piii.services.effects.TrainerEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MainActionServiceTest {

    @Mock
    private GameJpaRepository gameRepository;
    @Mock
    private PlayerStateJpaRepository playerStateRepository;
    @Mock
    private MoveValidator moveValidator;
    @Mock
    private CardService cardService;
    @Mock
    private GenericMapper genericMapper;
    @Mock
    private VictoryConditionService victoryConditionService;
    @Mock
    private TrainerEffectRegistry trainerEffectRegistry;
    @Mock
    private TrainerEffectStrategy trainerEffectStrategy;
    @Mock
    private GameService gameService;

    private MainActionService mainActionService;

    private GameStateEntity game;
    private PlayerStateEntity player;
    private ActiveCardEntity cardInHand;

    @BeforeEach
    void setUp() {
        mainActionService = new MainActionService(gameRepository, playerStateRepository,
                moveValidator, cardService, genericMapper, victoryConditionService, trainerEffectRegistry, gameService);

        when(gameService.enrichAndReturn(any())).thenAnswer(inv -> {
            GameStateEntity entity = inv.getArgument(0);
            return GameStateDTO.builder()
                    .gameId(entity.getGameId())
                    .phase(entity.getPhase())
                    .turnPhase(entity.getTurnPhase())
                    .turnPlayerId(entity.getTurnPlayerId())
                    .players(java.util.Map.of())
                    .build();
        });

        game = new GameStateEntity();
        game.setGameId("game-1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");

        player = new PlayerStateEntity();
        player.setPlayerId("player1");
        player.setUserId("user1");
        player.setHand(new ArrayList<>());
        player.setBench(new ArrayList<>());
        player.setDiscardPile(new ArrayList<>());

        cardInHand = new ActiveCardEntity();
        cardInHand.setInstanceId("hand-1");
        cardInHand.setStaticCardId("base1-1");
        cardInHand.setZone(CardZone.HAND);

        player.getHand().add(cardInHand);

        GameStateDTO dto = new GameStateDTO();
        lenient().when(genericMapper.map(any(GameStateEntity.class), eq(GameStateDTO.class)))
                .thenReturn(dto);

        lenient().when(playerStateRepository.findByUserId("user1"))
                .thenReturn(Optional.of(player));
    }

    // --- playBasicPokemon ---
    @Test
    void playBasicPokemon_normalFlow() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        pokemonCard.setStage("BASIC");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        doNothing().when(moveValidator).validatePlayBasicPokemon(any(), any(), anyString(), anyBoolean());

        mainActionService.playBasicPokemon(game, "user1", "hand-1", "0");

        assertTrue(player.getHand().isEmpty());
        assertEquals(1, player.getBench().size());
        assertTrue(player.isHasPlacedPokemon());
        verify(playerStateRepository).save(player);
    }

    @Test
    void playBasicPokemon_notPokemon_throwsException() {
        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(trainerCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playBasicPokemon(game, "user1", "hand-1", "0"));
    }

    @Test
    void playBasicPokemon_cardNotFound_throwsException() {
        when(cardService.getCardById("base1-1")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playBasicPokemon(game, "user1", "hand-1", "0"));
    }

    // --- attachEnergy ---
    @Test
    void attachEnergy_normalFlow() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-4");
        target.setAttachedEnergyCount(0);
        player.setActivePokemon(target);

        CardDTO energyCard = new CardDTO();
        energyCard.setSupertype("ENERGY");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(energyCard));

        mainActionService.attachEnergy(game, "user1", "hand-1", "target-1");

        assertEquals(1, target.getAttachedEnergyCount());
        assertTrue(player.getHand().isEmpty());
        assertTrue(player.isEnergyAttachedThisTurn());
        assertEquals(CardZone.DISCARD, cardInHand.getZone());
    }

    @Test
    void attachEnergy_cardNotFound_throwsException() {
        when(cardService.getCardById("base1-1")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.attachEnergy(game, "user1", "hand-1", "target-1"));
    }

    @Test
    void attachEnergy_notEnergy_throwsException() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.attachEnergy(game, "user1", "hand-1", "target-1"));
    }

    // --- evolvePokemon ---
    @Test
    void evolvePokemon_normalFlow() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-1");
        target.setAttachedEnergyCount(1);
        target.setDamageCounters(2);
        target.setEvolutionChainCardIds(new ArrayList<>());
        target.setZone(CardZone.BENCH);
        player.getBench().add(target);

        ActiveCardEntity evolutionInHand = new ActiveCardEntity();
        evolutionInHand.setInstanceId("hand-2");
        evolutionInHand.setStaticCardId("base1-2");
        evolutionInHand.setZone(CardZone.HAND);
        player.getHand().add(evolutionInHand);

        CardDTO targetCardDef = new CardDTO();
        targetCardDef.setStage("BASIC");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(targetCardDef));

        CardDTO evolutionCard = new CardDTO();
        evolutionCard.setSupertype("POKEMON");
        evolutionCard.setStage("STAGE_1");
        when(cardService.getCardById("base1-2")).thenReturn(Optional.of(evolutionCard));

        doNothing().when(moveValidator).validateEvolve(any(), any(), anyString());

        mainActionService.evolvePokemon(game, "user1", "hand-2", "target-1");

        assertFalse(player.getHand().contains(evolutionInHand));
        assertEquals(CardZone.DISCARD, evolutionInHand.getZone());
        assertTrue(player.getBench().stream().anyMatch(c -> c.getStaticCardId().equals("base1-2")));
    }

    @Test
    void evolvePokemon_notPokemon_throwsException() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-1");
        target.setEvolutionChainCardIds(new ArrayList<>());
        target.setZone(CardZone.BENCH);
        player.getBench().add(target);

        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        when(cardService.getCardById("base1-2")).thenReturn(Optional.of(trainerCard));

        ActiveCardEntity evolutionInHand = new ActiveCardEntity();
        evolutionInHand.setInstanceId("hand-2");
        evolutionInHand.setStaticCardId("base1-2");
        player.getHand().add(evolutionInHand);

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.evolvePokemon(game, "user1", "hand-2", "target-1"));
    }

    // --- playTrainerCard ---
    @Test
    void playTrainerCard_item_success() {
        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        trainerCard.setEffectType("ITEM");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(trainerCard));
        when(trainerEffectRegistry.getStrategy(trainerCard)).thenReturn(trainerEffectStrategy);

        mainActionService.playTrainerCard(game, "user1", "hand-1");

        verify(trainerEffectStrategy).apply(game, player, cardInHand, trainerCard);
    }

    @Test
    void playTrainerCard_supporter_success() {
        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        trainerCard.setEffectType("SUPPORTER");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(trainerCard));
        when(trainerEffectRegistry.getStrategy(trainerCard)).thenReturn(trainerEffectStrategy);

        mainActionService.playTrainerCard(game, "user1", "hand-1");

        verify(trainerEffectStrategy).apply(game, player, cardInHand, trainerCard);
    }

    @Test
    void playTrainerCard_stadium_success() {
        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        trainerCard.setEffectType("STADIUM");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(trainerCard));
        when(trainerEffectRegistry.getStrategy(trainerCard)).thenReturn(trainerEffectStrategy);

        mainActionService.playTrainerCard(game, "user1", "hand-1");

        verify(trainerEffectStrategy).apply(game, player, cardInHand, trainerCard);
    }

    @Test
    void playTrainerCard_notTrainer_throwsException() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTrainerCard(game, "user1", "base1-1"));
    }

    // --- declareAttack ---
    @Test
    void declareAttack_normalFlow() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        active.setStaticCardId("base1-4");
        active.setAttachedEnergyCount(3);
        player.setActivePokemon(active);

        AttackDTO attackDTO = new AttackDTO();
        attackDTO.setName("Ember");
        attackDTO.setBaseDamage(30);
        attackDTO.setEnergyCost(Map.of("FIRE", 1, "COLORLESS", 1));

        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        pokemonCard.setAttacks(List.of(attackDTO));
        when(cardService.getCardById("base1-4")).thenReturn(Optional.of(pokemonCard));

        doNothing().when(moveValidator).validateAttack(any(), anyInt());

        mainActionService.declareAttack(game, "user1", 0);

        assertEquals(TurnPhase.ATTACK_EXECUTION, game.getTurnPhase());
    }

    @Test
    void declareAttack_noActive_throwsException() {
        player.setActivePokemon(null);
        assertThrows(InvalidMoveException.class,
                () -> mainActionService.declareAttack(game, "user1", 0));
    }

    @Test
    void declareAttack_invalidIndex_throwsException() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        active.setStaticCardId("base1-4");
        player.setActivePokemon(active);

        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        pokemonCard.setAttacks(new ArrayList<>());
        when(cardService.getCardById("base1-4")).thenReturn(Optional.of(pokemonCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.declareAttack(game, "user1", 0));
    }

    @Test
    void playBasicPokemon_toActive() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        pokemonCard.setStage("BASIC");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        mainActionService.playBasicPokemon(game, "user1", "hand-1", null);

        assertTrue(player.getHand().isEmpty());
        assertNotNull(player.getActivePokemon());
        assertEquals(CardZone.ACTIVE, player.getActivePokemon().getZone());
        assertTrue(player.isHasPlacedPokemon());
    }

    @Test
    void attachEnergy_tracksEnergyType() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-4");
        target.setAttachedEnergyCount(0);
        target.setAttachedEnergyTypes(new ArrayList<>());
        player.setActivePokemon(target);

        CardDTO energyCard = new CardDTO();
        energyCard.setSupertype("ENERGY");
        energyCard.setEnergyType("FIRE");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(energyCard));

        mainActionService.attachEnergy(game, "user1", "hand-1", "target-1");

        assertEquals(1, target.getAttachedEnergyCount());
        assertEquals(1, target.getAttachedEnergyTypes().size());
        assertEquals("FIRE", target.getAttachedEnergyTypes().get(0));
    }

    @Test
    void attachEnergy_basicEnergyDiscarded() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-4");
        target.setAttachedEnergyCount(0);
        player.setActivePokemon(target);

        CardDTO energyCard = new CardDTO();
        energyCard.setSupertype("ENERGY");
        energyCard.setEnergyType("FIRE");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(energyCard));
        when(cardService.isBasicEnergy("base1-1")).thenReturn(true);

        mainActionService.attachEnergy(game, "user1", "hand-1", "target-1");

        assertTrue(player.getDiscardPile().contains("base1-1"));
    }

    @Test
    void evolvePokemon_Stage2() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-1");
        target.setAttachedEnergyCount(1);
        target.setEvolutionChainCardIds(new ArrayList<>());
        target.setZone(CardZone.BENCH);
        player.getBench().add(target);

        CardDTO targetCard = new CardDTO();
        targetCard.setStage("Stage 1");

        ActiveCardEntity evolutionInHand = new ActiveCardEntity();
        evolutionInHand.setInstanceId("hand-2");
        evolutionInHand.setStaticCardId("base1-2");
        evolutionInHand.setZone(CardZone.HAND);
        player.getHand().add(evolutionInHand);

        CardDTO evolutionCard = new CardDTO();
        evolutionCard.setSupertype("POKEMON");
        evolutionCard.setStage("Stage 2");
        when(cardService.getCardById("base1-2")).thenReturn(Optional.of(evolutionCard));
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(targetCard));

        mainActionService.evolvePokemon(game, "user1", "hand-2", "target-1");

        assertEquals(CardZone.DISCARD, evolutionInHand.getZone());
        assertTrue(player.getBench().stream().anyMatch(c -> c.getStaticCardId().equals("base1-2")));
    }

    @Test
    void evolvePokemon_clearsStatusConditions() {
        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-1");
        target.setAttachedEnergyCount(0);
        target.setEvolutionChainCardIds(new ArrayList<>());
        target.setZone(CardZone.BENCH);
        target.setStatusConditions(new ArrayList<>(List.of(CardState.ASLEEP)));
        player.getBench().add(target);

        CardDTO targetCard = new CardDTO();
        targetCard.setStage("BASIC");

        ActiveCardEntity evolutionInHand = new ActiveCardEntity();
        evolutionInHand.setInstanceId("hand-2");
        evolutionInHand.setStaticCardId("base1-2");
        evolutionInHand.setZone(CardZone.HAND);
        player.getHand().add(evolutionInHand);

        CardDTO evolutionCard = new CardDTO();
        evolutionCard.setSupertype("POKEMON");
        evolutionCard.setStage("Stage 1");
        when(cardService.getCardById("base1-2")).thenReturn(Optional.of(evolutionCard));
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(targetCard));

        mainActionService.evolvePokemon(game, "user1", "hand-2", "target-1");

        assertTrue(target.getStatusConditions().isEmpty());
    }

    @Test
    void playTrainerCard_stadiumAlreadyPlayed_throws() {
        CardDTO trainerCard = new CardDTO();
        trainerCard.setSupertype("TRAINER");
        trainerCard.setEffectType("STADIUM");
        player.setStadiumPlayedThisTurn(true);
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(trainerCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTrainerCard(game, "user1", "hand-1"));
    }

    @Test
    void playTrainerCard_cardNotFound_throws() {
        when(cardService.getCardById("base1-1")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTrainerCard(game, "user1", "hand-1"));
    }

    @Test
    void playTool_normalFlow() {
        CardDTO toolCard = new CardDTO();
        toolCard.setSupertype("TRAINER");
        toolCard.setEffectType("TOOL");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(toolCard));

        ActiveCardEntity target = new ActiveCardEntity();
        target.setInstanceId("target-1");
        target.setStaticCardId("base1-4");
        target.setAttachedEnergyCount(0);
        player.setActivePokemon(target);

        mainActionService.playTool(game, "user1", "hand-1", "target-1");

        assertEquals(cardInHand.getInstanceId(), target.getAttachedToolId());
        assertTrue(player.getHand().isEmpty());
        verify(playerStateRepository).save(player);
        verify(gameRepository).save(game);
    }

    @Test
    void playTool_notToolEffect_throws() {
        CardDTO itemCard = new CardDTO();
        itemCard.setSupertype("TRAINER");
        itemCard.setEffectType("ITEM");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(itemCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTool(game, "user1", "hand-1", "target-1"));
    }

    @Test
    void playTool_notTrainer_throws() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTool(game, "user1", "hand-1", "target-1"));
    }

    @Test
    void playTool_targetNotFound_throws() {
        CardDTO toolCard = new CardDTO();
        toolCard.setSupertype("TRAINER");
        toolCard.setEffectType("TOOL");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(toolCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playTool(game, "user1", "hand-1", "nonexistent"));
    }

    @Test
    void declareAttack_nonPokemonActive_throws() {
        ActiveCardEntity active = new ActiveCardEntity();
        active.setInstanceId("active-1");
        active.setStaticCardId("base1-4");
        player.setActivePokemon(active);

        CardDTO notPokemon = new CardDTO();
        notPokemon.setSupertype("ENERGY");
        when(cardService.getCardById("base1-4")).thenReturn(Optional.of(notPokemon));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.declareAttack(game, "user1", 0));
    }

    @Test
    void getPlayerState_userNotFound_throws() {
        when(playerStateRepository.findByUserId("unknown")).thenReturn(Optional.empty());

        assertThrows(GameNotFoundException.class,
                () -> mainActionService.playBasicPokemon(game, "unknown", "hand-1", null));
    }

    @Test
    void findCardInHand_cardNotFound_throws() {
        CardDTO pokemonCard = new CardDTO();
        pokemonCard.setSupertype("POKEMON");
        pokemonCard.setStage("BASIC");
        when(cardService.getCardById("base1-1")).thenReturn(Optional.of(pokemonCard));

        assertThrows(InvalidMoveException.class,
                () -> mainActionService.playBasicPokemon(game, "user1", "nonexistent", null));
    }
}
