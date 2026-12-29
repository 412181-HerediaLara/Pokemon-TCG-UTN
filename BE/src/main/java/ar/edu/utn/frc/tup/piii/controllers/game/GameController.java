package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.GamePhase;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.LobbyRoomDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayCardRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.SwitchRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.ConcedeRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.CreateGameRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.GameMoveRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.JoinGameRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.LeaveGameRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.request.SetDeckRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.GameJpaRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.services.game.AttackService;
import ar.edu.utn.frc.tup.piii.services.game.GameService;
import ar.edu.utn.frc.tup.piii.services.game.MainActionService;
import ar.edu.utn.frc.tup.piii.services.game.PokemonSwitchService;
import ar.edu.utn.frc.tup.piii.services.game.TurnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;
    private final MainActionService mainActionService;
    private final PokemonSwitchService pokemonSwitchService;
    private final GameJpaRepository gameRepository;
    private final TurnService turnService;
    private final AttackService attackService;
    private final UserRepository userRepository;

    public GameController(GameService gameService,
                          MainActionService mainActionService,
                          PokemonSwitchService pokemonSwitchService,
                          GameJpaRepository gameRepository,
                          TurnService turnService,
                          AttackService attackService,
                          UserRepository userRepository) {
        this.gameService = gameService;
        this.mainActionService = mainActionService;
        this.pokemonSwitchService = pokemonSwitchService;
        this.gameRepository = gameRepository;
        this.turnService = turnService;
        this.attackService = attackService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<GameStateDTO> createGame(@Valid @RequestBody CreateGameRequestDTO request) {
        GameStateDTO game = gameService.createGame(request.getUserId(), request.getDeckId());
        return ResponseEntity.status(HttpStatus.CREATED).body(game);
    }

    @PostMapping("/{gameId}/join")
    public ResponseEntity<GameStateDTO> joinGame(@PathVariable String gameId,
                                                   @Valid @RequestBody JoinGameRequestDTO request) {
        GameStateDTO game = gameService.joinGame(gameId, request.getUserId(), request.getDeckId());
        return ResponseEntity.ok(game);
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<GameStateDTO> getGame(@PathVariable String gameId) {
        GameStateDTO game = gameService.getGameState(gameId);
        return ResponseEntity.ok(game);
    }

    @PostMapping("/{gameId}/start")
    public ResponseEntity<GameStateDTO> startGame(@PathVariable String gameId,
                                                  @Valid @RequestBody GameMoveRequestDTO request) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        GameStateDTO updated = turnService.startFirstTurn(game);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{gameId}/moves/draw")
    public ResponseEntity<GameStateDTO> drawCard(@PathVariable String gameId,
                                                 @Valid @RequestBody GameMoveRequestDTO request) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        GameStateDTO updated = turnService.executeDrawCard(game, request.getUserId());
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{gameId}/moves/play")
    public ResponseEntity<GameStateDTO> playCard(@PathVariable String gameId,
                                                 @Valid @RequestBody PlayCardRequestDTO request) {
        GameStateEntity game = gameService.getGameEntityById(gameId);

        GameStateDTO result = switch (request.getActionType()) {
            case PLAY_BASIC -> mainActionService.playBasicPokemon(game, request.getUserId(), request.getCardId(), request.getTargetInstanceId());
            case ATTACH_ENERGY -> mainActionService.attachEnergy(game, request.getUserId(), request.getCardId(), request.getTargetInstanceId());
            case EVOLVE -> mainActionService.evolvePokemon(game, request.getUserId(), request.getCardId(), request.getTargetInstanceId());
            case TRAINER -> mainActionService.playTrainerCard(game, request.getUserId(), request.getCardId());
            case ATTACH_TOOL -> mainActionService.playTool(game, request.getUserId(), request.getCardId(), request.getTargetInstanceId());
        };

        return ResponseEntity.ok(result);
    }

    @PostMapping("/{gameId}/moves/attack")
    public ResponseEntity<GameStateDTO> attack(@PathVariable String gameId,
                                               @Valid @RequestBody GameMoveRequestDTO request) {
        GameStateEntity game = gameService.getGameEntityById(gameId);
        int attackIndex = request.getAttackIndex() != null ? request.getAttackIndex() : 0;
        GameStateDTO updated = attackService.executeAttack(game, request.getUserId(), attackIndex);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{gameId}/moves/switch")
    public ResponseEntity<GameStateDTO> switchPokemon(@PathVariable String gameId,
                                                       @Valid @RequestBody SwitchRequestDTO request) {
        GameStateEntity game = gameService.getGameEntityById(gameId);

        GameStateDTO result = pokemonSwitchService.retreat(game, request.getUserId(), request.getBenchTargetInstanceId());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/{gameId}/concede")
    public ResponseEntity<MatchResultDTO> concede(@PathVariable String gameId,
                                                    @Valid @RequestBody ConcedeRequestDTO request) {
        MatchResultDTO result = gameService.concede(gameId, request.getUserId());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{gameId}/history")
    public ResponseEntity<MatchResultDTO> getHistory(@PathVariable String gameId) {
        MatchResultDTO result = gameService.getHistory(gameId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/lobby")
    public ResponseEntity<List<LobbyRoomDTO>> getLobbyRooms() {
        List<GamePhase> lobbyPhases = List.of(GamePhase.AWAITING_PLAYERS, GamePhase.ACTIVE_PLAY, GamePhase.SETUP);
        List<GameStateEntity> games = gameRepository.findByPhaseIn(lobbyPhases);
        List<LobbyRoomDTO> rooms = games.stream().map(g -> LobbyRoomDTO.builder()
                .gameId(g.getGameId())
                .matchCode(g.getMatchCode())
                .hostId(g.getPlayer1Id())
                .player2Id(g.getPlayer2Id())
                .phase(g.getPhase())
                .player1Username(resolveUsername(g.getPlayer1Id()))
                .player2Username(resolveUsername(g.getPlayer2Id()))
                .build()
        ).collect(Collectors.toList());
        return ResponseEntity.ok(rooms);
    }

    @PostMapping("/{gameId}/leave")
    public ResponseEntity<GameStateDTO> leaveGame(@PathVariable String gameId,
                                                    @Valid @RequestBody LeaveGameRequestDTO request) {
        GameStateDTO result = gameService.leaveGame(gameId, request.getUserId());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{gameId}/set-deck")
    public ResponseEntity<GameStateDTO> setDeck(@PathVariable String gameId,
                                                  @Valid @RequestBody SetDeckRequestDTO request) {
        GameStateDTO result = gameService.setDeck(gameId, request.getUserId(), request.getDeckId());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{gameId}")
    public ResponseEntity<GameStateDTO> cancelGame(@PathVariable String gameId,
                                                    @RequestParam String userId) {
        GameStateDTO result = gameService.cancelGame(gameId, userId);
        return ResponseEntity.ok(result);
    }

    private String resolveUsername(String userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).map(u -> u.getUsername()).orElse(null);
    }
}
