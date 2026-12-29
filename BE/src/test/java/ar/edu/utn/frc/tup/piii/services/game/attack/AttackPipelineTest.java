package ar.edu.utn.frc.tup.piii.services.game.attack;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.domains.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.dtos.common.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.PlayerStateJpaRepository;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import ar.edu.utn.frc.tup.piii.services.validation.MoveValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttackPipelineTest {

    private AttackPipeline buildPipeline(List<AttackStep> steps) {
        return new AttackPipeline(steps, null, null, null, null, null, null);
    }

    @Test
    void executeFullChain() {
        AttackContext[] captured = new AttackContext[1];

        AttackStep step1 = new AttackStep() {
            private AttackStep next;
            public void setNext(AttackStep n) { this.next = n; }
            public void execute(AttackContext ctx) {
                ctx.setDamageResult(DamageResult.builder()
                        .baseDamage(40).finalDamage(40).damageCounters(4).build());
                if (next != null) next.execute(ctx);
            }
        };

        AttackStep step2 = new AttackStep() {
            private AttackStep next;
            public void setNext(AttackStep n) { this.next = n; }
            public void execute(AttackContext ctx) {
                ctx.setKnockoutOccurred(false);
                captured[0] = ctx;
            }
        };

        AttackPipeline pipeline = buildPipeline(List.of(step1, step2));

        AttackContext context = AttackContext.builder()
                .game(new GameStateEntity())
                .userId("user1")
                .build();

        AttackContext result = pipeline.execute(context);

        assertNotNull(captured[0]);
        assertNotNull(result.getDamageResult());
        assertEquals(4, result.getDamageResult().getDamageCounters());
        assertFalse(result.isKnockoutOccurred());
    }

    @Test
    void stopsOnAbort() {
        AttackStep step1 = new AttackStep() {
            private AttackStep next;
            public void setNext(AttackStep n) { this.next = n; }
            public void execute(AttackContext ctx) {
                ctx.setAbortReason("Test abort");
            }
        };

        AttackStep step2 = new AttackStep() {
            public void setNext(AttackStep n) {}
            public void execute(AttackContext ctx) {
                fail("Should not reach step after abort");
            }
        };

        AttackPipeline pipeline = buildPipeline(List.of(step1, step2));

        AttackContext context = AttackContext.builder().build();
        AttackContext result = pipeline.execute(context);

        assertEquals("Test abort", result.getAbortReason());
    }

    @Test
    void emptyPipelineReturnsContextImmediately() {
        AttackPipeline empty = buildPipeline(List.of());
        AttackContext context = AttackContext.builder().build();

        AttackContext result = empty.execute(context);

        assertNotNull(result);
    }

    @Test
    void pipelineAborted_whenAsleepBeforePhaseChange() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);

        AttackPipeline pipeline = new AttackPipeline(
                List.of(), moveValidator, null, playerRepository, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");
        game.setTurnPlayerId("player1");

        ActiveCardEntity activeAttacker = new ActiveCardEntity();
        activeAttacker.setInstanceId("att1");
        activeAttacker.setStatusConditions(List.of(CardState.ASLEEP));

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setPlayerId("player1");
        attackerState.setFirstTurnPlayed(true);
        attackerState.setActivePokemon(activeAttacker);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));

        assertTrue(ex.getMessage().contains("Asleep"));
        // Phase must not have advanced to ATTACK_EXECUTION on abort
        assertEquals(TurnPhase.MAIN_ACTION, game.getTurnPhase());
    }

    @Test
    void pipelineAborted_whenParalyzed() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);

        AttackPipeline pipeline = new AttackPipeline(
                List.of(), moveValidator, null, playerRepository, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");
        game.setTurnPlayerId("player1");

        ActiveCardEntity activeAttacker = new ActiveCardEntity();
        activeAttacker.setInstanceId("att1");
        activeAttacker.setStatusConditions(List.of(CardState.PARALYZED));

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setPlayerId("player1");
        attackerState.setFirstTurnPlayed(true);
        attackerState.setActivePokemon(activeAttacker);

        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));

        assertTrue(ex.getMessage().contains("Paralyzed"));
        // Phase must not have advanced to ATTACK_EXECUTION on abort
        assertEquals(TurnPhase.MAIN_ACTION, game.getTurnPhase());
    }

    @Test
    void executeFull_nullGame_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, null, null, null, null);

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(null, "player1", 0));
    }

    @Test
    void executeFull_wrongPhase_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, null, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.AWAITING_PLAYERS);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_wrongTurnPhase_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, null, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.DRAW_CARD);

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_wrongTurnOwner_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        doThrow(new InvalidMoveException("Not your turn"))
                .when(moveValidator).validateTurnOwnership(any(), eq("player2"));

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, null, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player2", 0));
    }

    @Test
    void executeFull_firstTurnNotPlayed_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(false);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_attackerStateNotFound_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");

        when(playerRepository.findById("player1")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_defenderStateNotFound_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, cardService, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_lookupAttack_nullAttacker_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, null, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        attackerState.setActivePokemon(null);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_lookupAttack_cardNotFound_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, cardService, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("unknown-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(new PlayerStateEntity()));
        when(cardService.getCardById("unknown-1")).thenReturn(Optional.empty());

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_lookupAttack_invalidIndex_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);

        AttackPipeline pipeline = new AttackPipeline(List.of(), moveValidator, null, playerRepository, cardService, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(new PlayerStateEntity()));
        CardDTO cardDTO = CardDTO.builder().attacks(List.of()).build();
        when(cardService.getCardById("pikachu-1")).thenReturn(Optional.of(cardDTO));

        assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
    }

    @Test
    void executeFull_abortReason_throws() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);

        AttackStep abortStep = new AttackStep() {
            public void setNext(AttackStep n) {}
            public void execute(AttackContext ctx) {
                ctx.setAbortReason("Something went wrong");
            }
        };

        AttackPipeline pipeline = new AttackPipeline(List.of(abortStep), moveValidator, null, playerRepository, cardService, null, null);

        GameStateEntity game = new GameStateEntity();
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(new PlayerStateEntity()));

        AttackDTO attackDTO = AttackDTO.builder()
                .name("Quick Attack")
                .baseDamage(30)
                .energyCost(Map.of("COLORLESS", 1))
                .build();
        CardDTO cardDTO = CardDTO.builder().attacks(List.of(attackDTO)).build();
        when(cardService.getCardById("pikachu-1")).thenReturn(Optional.of(cardDTO));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> pipeline.executeFull(game, "player1", 0));
        assertTrue(ex.getMessage().contains("atacar"));
    }

    @Test
    void executeFull_suddenDeath_callsHandleSuddenDeath() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);
        GameService gameService = mock(GameService.class);
        TurnService turnService = mock(TurnService.class);
        GenericMapper genericMapper = mock(GenericMapper.class);

        AttackStep step = new AttackStep() {
            public void setNext(AttackStep n) {}
            public void execute(AttackContext ctx) {
                ctx.getGame().setPhase(GamePhase.SUDDEN_DEATH);
            }
        };

        AttackPipeline pipeline = new AttackPipeline(List.of(step), moveValidator, turnService, playerRepository, cardService, genericMapper, gameService);

        GameStateEntity game = new GameStateEntity();
        game.setGameId("game1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(new PlayerStateEntity()));

        AttackDTO attackDTO = AttackDTO.builder()
                .name("Quick Attack")
                .baseDamage(30)
                .energyCost(Map.of("COLORLESS", 1))
                .build();
        CardDTO cardDTO = CardDTO.builder().attacks(List.of(attackDTO)).build();
        when(cardService.getCardById("pikachu-1")).thenReturn(Optional.of(cardDTO));
        when(gameService.enrichAndReturn(game)).thenReturn(GameStateDTO.builder().build());

        pipeline.executeFull(game, "player1", 0);

        verify(gameService).handleSuddenDeath(game);
        verify(turnService, never()).executeBetweenTurns(any());
    }

    @Test
    void executeFull_finished_skipsBetweenTurns() {
        MoveValidator moveValidator = mock(MoveValidator.class);
        PlayerStateJpaRepository playerRepository = mock(PlayerStateJpaRepository.class);
        CardService cardService = mock(CardService.class);
        GameService gameService = mock(GameService.class);
        TurnService turnService = mock(TurnService.class);
        GenericMapper genericMapper = mock(GenericMapper.class);

        AttackStep step = new AttackStep() {
            public void setNext(AttackStep n) {}
            public void execute(AttackContext ctx) {
                ctx.getGame().setPhase(GamePhase.FINISHED);
            }
        };

        AttackPipeline pipeline = new AttackPipeline(List.of(step), moveValidator, turnService, playerRepository, cardService, genericMapper, gameService);

        GameStateEntity game = new GameStateEntity();
        game.setGameId("game1");
        game.setPhase(GamePhase.ACTIVE_PLAY);
        game.setTurnPhase(TurnPhase.MAIN_ACTION);
        game.setTurnPlayerId("player1");
        game.setPlayer1Id("player1");
        game.setPlayer2Id("player2");

        PlayerStateEntity attackerState = new PlayerStateEntity();
        attackerState.setFirstTurnPlayed(true);
        ActiveCardEntity attacker = new ActiveCardEntity();
        attacker.setInstanceId("att1");
        attacker.setStaticCardId("pikachu-1");
        attacker.setStatusConditions(new ArrayList<>());
        attackerState.setActivePokemon(attacker);
        when(playerRepository.findById("player1")).thenReturn(Optional.of(attackerState));
        when(playerRepository.findById("player2")).thenReturn(Optional.of(new PlayerStateEntity()));

        AttackDTO attackDTO = AttackDTO.builder()
                .name("Quick Attack")
                .baseDamage(30)
                .energyCost(Map.of("COLORLESS", 1))
                .build();
        CardDTO cardDTO = CardDTO.builder().attacks(List.of(attackDTO)).build();
        when(cardService.getCardById("pikachu-1")).thenReturn(Optional.of(cardDTO));
        when(gameService.enrichAndReturn(game)).thenReturn(GameStateDTO.builder().build());

        pipeline.executeFull(game, "player1", 0);

        verify(turnService, never()).executeBetweenTurns(any());
        verify(gameService, never()).handleSuddenDeath(any());
    }

    @Test
    void pipelineCompletes_allSevenSteps() {
        // Chain of Responsibility: each step calls next, all 7 must execute in order
        List<String> executed = new ArrayList<>();
        List<AttackStep> steps = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            final int index = i;
            steps.add(new AttackStep() {
                private AttackStep next;
                public void setNext(AttackStep n) { this.next = n; }
                public void execute(AttackContext ctx) {
                    executed.add("step" + index);
                    if (next != null) next.execute(ctx);
                }
            });
        }

        AttackPipeline pipeline = buildPipeline(steps);
        AttackContext context = AttackContext.builder().build();
        pipeline.execute(context);

        assertEquals(7, executed.size());
        for (int i = 0; i < 7; i++) {
            assertEquals("step" + i, executed.get(i));
        }
    }
}
