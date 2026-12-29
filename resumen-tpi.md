# Resumen TPI - Pokémon TCG Clone (Backend)

> **Stack**: Java 21, Spring Boot 3.4.3, Maven, H2/PostgreSQL, JPA, WebSocket STOMP, JWT  
> **Propósito**: Clon del juego de cartas Pokémon TCG para la materia Programación 3 (UTN-FRC)

---

## Índice

1. [Arquitectura General](#1-arquitectura-general)
2. [Estructura del Proyecto](#2-estructura-del-proyecto)
3. [Enums (Dominios)](#3-enums)
4. [Entidades JPA (Base de Datos)](#4-entidades-jpa)
5. [Modelos de Dominio (POJO)](#5-modelos-de-dominio)
6. [DTOs (Data Transfer Objects)](#6-dtos)
7. [Servicios - Lógica de Negocio](#7-servicios)
   - [AuthService](#71-authservice)
   - [CardService](#72-cardservice)
   - [CardSyncService](#73-cardsyncservice)
   - [DeckService](#74-deckservice)
   - [GameService](#75-gameservice)
   - [GameSetupService](#76-gamesetupservice)
   - [TurnService](#77-turnservice)
   - [MainActionService](#78-mainactionservice)
   - [AttackPipeline y Steps](#79-attackpipeline)
   - [DamageCalculationService](#710-damagecalculationservice)
   - [PokemonSwitchService](#711-pokemonswitchservice)
   - [VictoryConditionService](#712-victoryconditionservice)
   - [GameEngineFacade](#713-gameenginefacade)
   - [GameLogService](#714-gamelogservice)
   - [MatchResultService](#715-matchresultservice)
   - [Efectos de Trainer](#716-efectos-de-trainer)
   - [Validaciones (MoveValidator, DeckValidator)](#717-validaciones)
8. [Controladores REST](#8-controladores-rest)
9. [WebSocket - Tiempo Real](#9-websocket)
10. [Configuraciones](#10-configuraciones)
11. [Testing](#11-testing)
12. [Glosario Rápido](#12-glosario-rápido)

---

## 1. Arquitectura General

```
┌─────────────────────┐     ┌──────────────────────┐     ┌──────────────────┐
│   Frontend Angular  │◄───►│   REST API (HTTP)    │◄───►│   Auth (JWT)     │
│                     │     │   WebSocket (STOMP)   │     └──────────────────┘
└─────────────────────┘     └───────┬──────────────┘
                                    │
                          ┌─────────▼──────────┐
                          │    Game Engine      │
                          │  (Servicios Java)   │
                          └─────────┬──────────┘
                                    │
                          ┌─────────▼──────────┐
                          │     Base de Datos   │
                          │  H2 / PostgreSQL    │
                          └────────────────────┘
```

**Patrón principal**: Servicios con inyección de dependencias por constructor.  
**DTOs en la API**: Los servicios devuelven DTOs, nunca entidades JPA directamente.  
**Chain-of-Responsibility**: El pipeline de ataque usa este patrón con 7 pasos encadenados.  
**Strategy Pattern**: Los efectos de cartas Trainer usan este patrón.  
**Facade Pattern**: `GameEngineFacade` orquesta todos los servicios del juego.

---

## 2. Estructura del Proyecto

```
BE/src/main/java/ar/edu/utn/frc/tup/piii/
├── Application.java                  # Entry point Spring Boot
├── configs/                          # Configuraciones Spring
│   ├── AsyncConfig.java             # Hilos async para sync de catálogo
│   ├── JpaConfig.java               # Config JPA
│   ├── JwtAuthFilter.java           # Filtro de autenticación JWT
│   ├── MappersConfig.java           # ModelMapper bean
│   ├── RestTemplateConfig.java      # RestTemplate bean
│   ├── SecurityConfig.java          # Seguridad Spring
│   ├── SeedDataLoader.java          # Carga inicial de datos
│   ├── SpringDocConfig.java         # Swagger/OpenAPI
│   ├── WebConfig.java               # Config web (CORS)
│   └── WebSocketConfig.java         # Config STOMP/WebSocket
├── controllers/                      # Controladores REST
│   ├── auth/AuthController.java
│   ├── card/CardController.java
│   ├── deck/DeckController.java
│   ├── game/GameController.java
│   ├── game/GameLogController.java
│   ├── game/MatchResultController.java
│   ├── PingController.java
│   └── user/{UserController, FriendController, UserProfileController}.java
├── domains/
│   ├── entities/                    # Entidades JPA
│   ├── enums/                       # Enumeraciones
│   └── model/                       # POJOs de dominio (sin persistencia)
├── dtos/                            # DTOs
│   ├── common/                      # DTOs compartidos
│   ├── external/                    # DTOs para API externa
│   └── request/                     # DTOs de request
├── exceptions/                      # Excepciones custom
├── repositories/                    # Repositorios JPA + Cache
└── services/                        # Lógica de negocio
    ├── auth/
    ├── card/
    ├── deck/
    ├── effects/                     # Efectos de cartas Trainer
    ├── game/
    │   ├── attack/                  # Pipeline de ataque
    │   │   └── steps/               # Steps del pipeline
    │   └── damage/                  # Modificadores de daño
    ├── user/
    └── validation/
```

---

## 3. Enums

### GamePhase - Fases globales de la partida
```
AWAITING_PLAYERS → SETUP → ACTIVE_PLAY → FINISHED / CANCELLED / SUDDEN_DEATH
```
- `AWAITING_PLAYERS`: Sala de espera, se necesita un segundo jugador
- `SETUP`: Configuración inicial (barajar, repartir, mulligan, premios)
- `ACTIVE_PLAY`: Juego en curso
- `FINISHED`: Partida terminada
- `CANCELLED`: Cancelada por el host
- `SUDDEN_DEATH`: Muerte súbita (victoria y derrota simultáneas)

### TurnPhase - Fases del turno
```
DRAW_CARD → MAIN_ACTION → ATTACK_EXECUTION → BETWEEN_TURNS → (vuelve a DRAW_CARD)
```
- `DRAW_CARD`: Robo obligatorio de 1 carta
- `MAIN_ACTION`: Fase principal (jugar energía, Pokémon, entrenadores, retirar)
- `ATTACK_EXECUTION`: Ejecución del ataque
- `BETWEEN_TURNS`: Procesamiento entre turnos (estados, cambio de turno)

### Otros enums importantes
- **CardZone**: `HAND`, `ACTIVE`, `BENCH`, `DISCARD`, `STADIUM` - dónde está una carta
- **CardState**: `POISONED`, `BURNED`, `ASLEEP`, `PARALYZED`, `CONFUSED` - condiciones de estado
- **SuperType**: `POKEMON`, `TRAINER`, `ENERGY` - tipo de carta
- **PokemonStage**: `BASIC`, `STAGE_1`, `STAGE_2` - etapa evolutiva
- **EnergyType**: `FIRE`, `WATER`, `GRASS`, `LIGHTNING`, etc.
- **VictoryType**: `PRIZE_OUT`, `BENCH_OUT`, `DECK_OUT`, `TIMEOUT`, `CONCEDE`
- **TrainerEffectType**: `ITEM`, `SUPPORTER`, `STADIUM`, `ACE_SPEC`, `TOOL`
- **FriendshipStatus**: `PENDING`, `ACCEPTED`, `BLOCKED`
- **UserRole**: `USER`, `ADMIN`

---

## 4. Entidades JPA

### CardEntity (abstracta) - Catálogo de cartas
- `id` (PK), `name`, `rarity`
- Herencia de tabla única (`@Inheritance SINGLE_TABLE`)
- Discriminador por `supertype` → `PokemonCardEntity`, `TrainerCardEntity`, `EnergyCardEntity`

### PokemonCardEntity extends CardEntity
- `hp`, `types` (lista de strings), `stage` (BASIC/STAGE_1/STAGE_2)
- `evolvesFrom`, `attacks` (lista de AttackEntity), `retreatCost`, `convertedRetreatCost`
- `weaknesses`, `resistances` (formato "TYPE:VALUE" ej: "FIRE:30")

### TrainerCardEntity extends CardEntity
- `effectType` (ITEM/SUPPORTER/STADIUM/ACE_SPEC)
- `text` (descripción del efecto)

### EnergyCardEntity extends CardEntity
- `energyType` (FIRE, WATER, GRASS, etc.)

### AttackEntity (embebida en PokemonCardEntity)
- `name`, `baseDamage`, `text` (efectos secundarios)
- `energyCost` (Map<String,Integer> ej: {FIRE:1, COLORLESS:2})

### GameStateEntity - Estado de la partida
- `gameId` (PK, UUID string)
- `phase` (GamePhase), `turnPhase` (TurnPhase)
- `turnPlayerId`, `turnExpiresAt` (Instant)
- `player1Id`, `player2Id`, `player1DeckId`, `player2DeckId`
- `matchCode` (código de 6 caracteres para unirse)
- `activeStadium` (ActiveCardEntity opcional)

### PlayerStateEntity - Estado de un jugador
- `playerId` (PK), `userId`
- `hand` (List<ActiveCardEntity> con SQLRestriction zone=HAND)
- `bench` (List<ActiveCardEntity> con SQLRestriction zone=BENCH)
- `activePokemon` (ActiveCardEntity)
- `deckCardIds` (List<String>), `prizeCardIds` (List<String>), `discardPile` (List<String>)
- Banderas por turno: `energyAttachedThisTurn`, `supporterPlayedThisTurn`, `retreatUsedThisTurn`, `stadiumPlayedThisTurn`
- `firstTurnPlayed`, `hasPlacedPokemon`, `mustSkipDraw`, `mulligansReceived`

### ActiveCardEntity - Instancia de carta en juego
- `instanceId` (PK, UUID), `staticCardId` (referencia a CardEntity)
- `damageCounters` (1 counter = 10 HP), `attachedEnergyCount`
- `statusConditions` (List<CardState>)
- `zone` (CardZone), `evolutionChainCardIds` (historial evolutivo)
- `attachedEnergyTypes` (List<String>), `attachedToolId`

### Otras entidades
- **MatchResultEntity**: resultado de partida (gameId, winnerId, loserId, victoryType, playedAt)
- **GameLogEntity**: log de acciones (gameId, playerId, actionType, description, timestamp)
- **UserEntity**: usuarios (id, username, email, passwordHash, role, etc.)
- **RefreshTokenEntity**: tokens de refresco JWT
- **FriendshipEntity**: amistades entre usuarios
- **DeckEntity**: mazos (id, userId, name, staticCardIds)

---

## 5. Modelos de Dominio

Son POJOs equivalentes a las entidades pero sin anotaciones JPA. Se usan como capa intermedia para mapear Entity → Domain → DTO usando ModelMapper.

- `Card`, `PokemonCard`, `TrainerCard`, `EnergyCard` (herencia)
- `GameState`, `PlayerState`, `ActiveCard`, `Attack`
- `Deck`, `User`, `GameLog`, `MatchResult`, `DamageResult`

---

## 6. DTOs

### Carpeta `common/`
- `CardDTO`, `PokemonCardDTO`, `AttackDTO` - catálogo de cartas
- `GameStateDTO`, `PlayerStateDTO`, `ActiveCardDTO` - estado del juego
- `DeckDTO`, `MatchResultDTO`, `GameLogDTO`
- `UserDTO`, `FriendDTO`, `FriendRequestDTO`
- `LobbyRoomDTO` - salas disponibles
- `LoginRequestDTO`, `RegisterRequestDTO`, `RefreshTokenRequestDTO`
- `PlayCardRequestDTO`, `SwitchRequestDTO`, `UpdateProfileRequestDTO`
- `ErrorApi`, `SaveCardResponse`

### Carpeta `request/`
- `CreateGameRequestDTO`, `JoinGameRequestDTO`, `SetDeckRequestDTO`
- `GameMoveRequestDTO`, `DrawCardRequestDTO`, `AttackRequestDTO`
- `ConcedeRequestDTO`, `LeaveGameRequestDTO`

### Carpeta `external/`
- `CardCatalogResponse`, `CardCatalogEntry` - respuesta de pokemontcg.io

---

## 7. Servicios

### 7.1 AuthService

**Ubicación**: `services/auth/AuthService.java`  
**Propósito**: Registro, autenticación, refresh y validación de tokens JWT.

| Método | Descripción |
|--------|-------------|
| `register(RegisterRequestDTO)` | Crea usuario (BCrypt), genera JWT + refresh token |
| `authenticate(LoginRequestDTO)` | Valida credenciales, maneja bloqueo por 5 intentos fallidos (15 min) |
| `refreshToken(RefreshTokenRequestDTO)` | Refresca access token usando refresh token |
| `validateToken(String token)` | Valida que el JWT sea válido y el usuario exista |

**Flujo de autenticación**:
1. Usuario se registra con username, email, password
2. Password se hashea con BCrypt, se guarda en DB
3. Se genera JWT con claims: userId, username, role, iat, exp
4. Se genera refresh token (UUID, 30 días de expiración)
5. En login: si hay 5 intentos fallidos, cuenta bloqueada 15 min

### 7.2 CardService

**Ubicación**: `services/card/CardService.java` (interfaz) y `CardServiceImplementation.java`  
**Propósito**: CRUD de cartas del catálogo, búsqueda con filtros, cache.

| Método | Descripción |
|--------|-------------|
| `getCardById(String id)` | Busca carta: primero en cache Caffeine, luego en DB |
| `getCardBySuperType(String, Pageable)` | Paginación por supertype |
| `getAll()` | Todas las cartas |
| `getCardPaginated(Pageable)` | Paginación general |
| `searchCards(...)` | Búsqueda por tipo, efecto, rareza, nombre (Specifications JPA) |
| `saveCard(CardDTO)` | Guarda nueva carta |
| `isBasicEnergy(String cardId)` | Detecta si es energía básica por tipo o nombre |
| `getCacheSize()` | Tamaño del cache |

**Cache**: Caffeine Cache con TTL de 12h, capacidad máxima 10,000 cartas.

### 7.3 CardSyncService

**Ubicación**: `services/card/CardSyncService.java`  
**Propósito**: Sincroniza el catálogo desde la API externa `pokemontcg.io` al iniciar la app.

**Método principal**:
- `syncCatalog()`: Se ejecuta al `ApplicationReadyEvent` con `@Async`
- Fetch paginado (250 por página) del set `xy1`
- Máximo 3 reintentos con backoff exponencial
- Convierte `CardCatalogEntry` → `PokemonCardEntity` / `TrainerCardEntity` / `EnergyCardEntity`
- Guarda en DB y en cache simultáneamente
- Parsea HP, daño, costes de energía, debilidades, resistencias

### 7.4 DeckService

**Ubicación**: `services/deck/DeckService.java`  
**Propósito**: CRUD de mazos con validación.

| Método | Descripción |
|--------|-------------|
| `createDeck(DeckDTO)` | Crea mazo, valida con DeckValidator |
| `getDecksByUserId(String)` | Lista mazos del usuario |
| `getDeckById(String)` | Obtiene mazo por ID |
| `updateDeck(String, DeckDTO)` | Actualiza mazo, re-valida |
| `deleteDeck(String)` | Elimina mazo |

### 7.5 GameService

**Ubicación**: `services/game/GameService.java`  
**Propósito**: Ciclo de vida de la partida (creación, unión, finalización).

| Método | Descripción |
|--------|-------------|
| `createGame(userId, deckId)` | Crea partida en fase AWAITING_PLAYERS. Valida que el usuario no tenga otra partida activa |
| `joinGame(gameId, userId, deckId)` | Une segundo jugador. Si ambos tienen deck → dispara SETUP |
| `getGameState(gameId)` | Estado actual de la partida |
| `setDeck(gameId, userId, deckId)` | Asigna mazo a jugador en sala |
| `concede(gameId, userId)` | Rendición: crea MatchResult con VictoryType.CONCEDE |
| `cancelGame(gameId, userId)` | Cancela partida (solo host, solo en AWAITING_PLAYERS) |
| `leaveGame(gameId, userId)` | Abandona la sala (solo jugador 2) |
| `handleSuddenDeath(game)` | Activa muerte súbita (1 carta de premio) |

**Métodos privados importantes**:
- `startSetup(entity)`: Cambia fase a SETUP y ejecuta `GameSetupService.executeSETUP()`
- `enrichWithPlayerState(dto, entity)`: Agrega PlayerStateDTO al GameStateDTO final
- `toPlayerStateDTO(entity)`: Mapea PlayerStateEntity → PlayerStateDTO

### 7.6 GameSetupService

**Ubicación**: `services/game/GameSetupService.java`  
**Propósito**: Configuración inicial de la partida (fase SETUP).

| Método | Descripción |
|--------|-------------|
| `executeSETUP(GameStateEntity)` | **Orquesta todo el setup**: 1. Construye PlayerStates 2. Baraja 3. Reparte 7 cartas 4. Mulligan 5. Coloca 6 premios 6. Selecciona primer jugador 7. Persiste |
| `shuffleDeck(List<String>)` | Baraja Fisher-Yates (`Collections.shuffle`) |
| `drawCards(PlayerState, int count)` | Roba N cartas del deck a la mano, creando ActiveCards con instanceId UUID |
| `hasBasicPokemon(PlayerState)` | Verifica si la mano tiene al menos 1 Pokémon Básico |
| `applyMulligan(GameState, PlayerState, PlayerState)` | Si un jugador no tiene Básicos: devuelve mano al deck, re-baraja, roba 7 otra vez. El oponente roba 1 carta extra por cada mulligan |
| `placePrizeCards(PlayerState)` | Toma 6 cartas del tope del deck como premios |
| `selectFirstPlayer(GameState, player1Id, player2Id)` | Random: 50% cada jugador |
| `executeSuddenDeath(GameStateEntity)` | Muerte súbita: 1 carta de premio, nuevo turno aleatorio |

**Constantes**: 7 cartas iniciales, 6 premios, 60 cartas de deck, 100 intentos máximos de mulligan, timeout de 2 min.

### 7.7 TurnService

**Ubicación**: `services/game/TurnService.java`  
**Propósito**: Máquina de estados del turno (FSM: DRAW_CARD → MAIN_ACTION → ATTACK_EXECUTION → BETWEEN_TURNS).

| Método | Descripción |
|--------|-------------|
| `isPlayerTurn(game, userId)` | Verifica si es el turno del jugador |
| `getCurrentPhase(game)` | Fase actual del turno |
| `executeDrawCard(game, userId)` | **SPEC-GAME-004**: Roba 1 carta del deck a la mano. Si el deck está vacío → FINISHED (DECK_OUT). Si `mustSkipDraw=true` (primer turno) → salta el robo. Transiciona a MAIN_ACTION |
| `startFirstTurn(game)` | Inicia el primer turno en DRAW_CARD |
| `transitionToMainAction(game)` | Fuerza transición a MAIN_ACTION |
| `transitionToAttack(game)` | Transiciona a ATTACK_EXECUTION |
| `executeBetweenTurns(game)` | **SPEC-GAME-007**: 1. Procesa estados (POISONED: +1 counter, BURNED: 50% +2 counters, ASLEEP: 50% despierta, PARALYZED: se cura) 2. Verifica DECK_OUT y BENCH_OUT del oponente 3. Resetea banderas del turno 4. Cambia turno al oponente |
| `handleTimeout(game)` | Timeout de 30 segundos: saltea la fase actual y cambia turno |

**Procesamiento de estados** (orden estricto):
1. `POISONED`: +1 damage counter (10 daño)
2. `BURNED`: 50% tails → +2 counters; heads → se cura
3. `ASLEEP`: 50% heads → despierta
4. `PARALYZED`: se cura automáticamente (1 turno)

### 7.8 MainActionService

**Ubicación**: `services/game/MainActionService.java`  
**Propósito**: Acciones de la fase MAIN_ACTION (jugar cartas).

| Método | Descripción |
|--------|-------------|
| `playBasicPokemon(game, userId, cardId, targetInstanceId)` | Pone Pokémon Básico de la mano al Activo (si targetInstanceId es null/vacío) o a la Banca |
| `attachEnergy(game, userId, cardId, targetInstanceId)` | Adjunta energía de la mano a un Pokémon en juego. Máximo 1 por turno. Incrementa `attachedEnergyCount` y agrega tipo de energía |
| `evolvePokemon(game, userId, cardId, targetInstanceId)` | Evoluciona: Básico → Stage 1, Stage 1 → Stage 2. Limpia condiciones de estado, preserva daño y energía |
| `playTrainerCard(game, userId, cardId)` | Juega carta Trainer: ITEM (descarta), SUPPORTER (descarta + marca flag), STADIUM (reemplaza estadio activo) |
| `playTool(game, userId, cardId, targetInstanceId)` | Equipa herramienta a un Pokémon (máximo 1 por Pokémon) |
| `declareAttack(game, userId, attackIndex)` | Declara intención de ataque, valida energía, transiciona a ATTACK_EXECUTION |

**Validaciones**: Cada acción llama a `MoveValidator` correspondiente antes de mutar el estado.

### 7.9 AttackPipeline

**Ubicación**: `services/game/attack/`

#### AttackPipeline.java
**Patrón**: Chain-of-Responsibility. Una lista de `AttackStep` se encadena secuencialmente.

| Método | Descripción |
|--------|-------------|
| `executeFull(game, userId, attackIndex)` | Punto de entrada principal. Busca atacante/defensor, valida estado del juego (fase, turno, estados dormido/paralizado), ejecuta pipeline, procesa knockout o between-turns |
| `execute(AttackContext)` | Ejecuta la cadena de steps desde el primero |

#### AttackContext.java
Objeto que viaja por el pipeline con:
- `game`, `userId`, `opponentId`
- `attackerActive`, `defenderActive`, `attack` (AttackEntity)
- `damageResult` (se llena en DamageCalculationStep)
- `knockoutOccurred`, `abortReason` (para abortar el ataque)

#### AttackStep.java (interfaz)
```java
void setNext(AttackStep next);
void execute(AttackContext context);
```

#### Los 7 Steps (en orden):

| Step | Orden | Función |
|------|-------|---------|
| `FirstTurnAttackBlockStep` | 0 | Bloquea ataque en el primer turno del jugador |
| `EnergyValidationStep` | 1 | Valida que tenga suficiente energía para el ataque |
| `ConfusionCheckStep` | 2 | 50% de autodaño (30) si está confuso. Bloquea si dormido/paralizado |
| `TargetSelectionStep` | 3 | Verifica que atacante y defensor existan |
| `PreAttackEffectStep` | 4 | **Placeholder** para efectos pre-ataque |
| `DamageCalculationStep` | 5 | Calcula daño mediante `DamageCalculationService` |
| `PostDamageEffectStep` | 6 | **Placeholder** para efectos post-daño |
| `KnockoutResolutionStep` | 7 | Aplica daño, verifica KO, entrega premios (1 normal, 2 si es EX), promociona de banca |

### 7.10 DamageCalculationService

**Ubicación**: `services/game/DamageCalculationService.java`  
**Propósito**: Calcula el daño final de un ataque.

**Fórmula de daño**:
```
daño_base + modificadores_atacante → debilidad(x2) → resistencia(-20) → modificadores_defensor
```

**Métodos**:

| Método | Descripción |
|--------|-------------|
| `calculateDamage(attacker, defender, attack)` | Calcula daño completo: base → attackerModifiers → weakness(x2) → resistance(-20) → defenderModifiers → /10 = damageCounters |
| `resolveWeakness(attacker, defender)` | Busca en `defender.weaknesses` si hay match con el tipo del atacante → x2 |
| `resolveResistance(attacker, defender)` | Busca en `defender.resistances` el valor de reducción (formato "TYPE:VALOR") |
| `setAttackerModifiers(List)` | Configura modificadores del atacante |
| `setDefenderModifiers(List)` | Configura modificadores del defensor |

#### DamageModifier.java (FunctionalInterface)
```java
int modify(int currentDamage, ActiveCardEntity attacker, ActiveCardEntity defender, AttackEntity attack);
```

#### DamageResult.java (model)
Resultado del cálculo con: `baseDamage`, `attackerModifier`, `weaknessModifier`, `resistanceModifier`, `defenderModifier`, `finalDamage`, `damageCounters`.

### 7.11 PokemonSwitchService

**Ubicación**: `services/game/PokemonSwitchService.java`  
**Propósito**: Retiro y promoción de Pokémon.

| Método | Descripción |
|--------|-------------|
| `promoteBench(game, userId, benchInstanceId)` | Promueve Pokémon de la banca al activo (solo si activo está vacío, ej: después de KO) |
| `retreat(game, userId, benchTargetId)` | Retira el activo a la banca y promueve otro. Paga coste de retiro (descarta energías). Limpia estados del que se retira |

**Validaciones**: Solo 1 retiro por turno, no se puede retirar si está paralizado, debe haber banca disponible.

### 7.12 VictoryConditionService

**Ubicación**: `services/game/VictoryConditionService.java`  
**Propósito**: Verifica condiciones de victoria sobre modelos de dominio (no entidades).

| Método | Descripción |
|--------|-------------|
| `checkAfterAction(game, playerId)` | Verifica PRIZE_OUT, DECK_OUT, BENCH_OUT |
| `checkPrizeOut(player)` | True si el jugador tomó todos sus premios (lista vacía) |
| `checkDeckOut(player)` | True si el deck está vacío (no quedan cartas por robar) |
| `checkBenchOut(player)` | True si no tiene activo ni banca (todos KO) |
| `checkSuddenDeath(prizeOut, benchOut)` | True si ambos ocurren simultáneamente |

### 7.13 GameEngineFacade

**Ubicación**: `services/game/GameEngineFacade.java`  
**Propósito**: Fachada que orquesta todos los servicios del juego. Es el punto de entrada único para las acciones del juego.

| Método | Descripción |
|--------|-------------|
| `startGame(gameId)` | Inicia el primer turno |
| `drawCard(gameId, userId)` | Roba carta + log + broadcast |
| `playCard(gameId, userId, cardId, actionType, targetInstanceId)` | Juega carta según actionType (PLAY_BASIC, ATTACH_ENERGY, EVOLVE, TRAINER, ATTACH_TOOL) + log + broadcast |
| `declareAttack(gameId, userId, attackIndex)` | Ejecuta pipeline de ataque + log + broadcast |
| `promoteBench(gameId, userId, benchInstanceId)` | Promueve de banca + log + broadcast |
| `retreat(gameId, userId, benchTargetId)` | Retiro + log + broadcast |
| `endTurn(gameId, userId)` | Termina turno (valida que haya Pokémon activo) + log + broadcast |
| `concede(gameId, userId)` | Rendición + log + broadcast |

**Métodos privados de resolución de nombres**:
- `resolveHandCardName(userId, instanceId)` → nombre de carta en mano
- `resolveInPlayCardName(userId, instanceId)` → nombre de carta en juego
- `resolveActivePokemonName(userId)` → nombre del activo
- `resolveAttackDescription(userId, attackIndex)` → nombre del ataque

### 7.14 GameLogService

**Ubicación**: `services/game/GameLogService.java`  
**Propósito**: Auditoría de acciones en partidas.

| Método | Descripción |
|--------|-------------|
| `logAction(game, userId, actionType, description)` | Persiste un log de acción |
| `getLogsByGameId(gameId)` | Obtiene logs de una partida |
| `getLogsByPlayerId(playerId)` | Logs por jugador |
| `getLogById(id)` | Log por ID |
| `createLog(dto)` | Crea log desde DTO |

### 7.15 MatchResultService

**Ubicación**: `services/game/MatchResultService.java`  
**Propósito**: Consultas de resultados de partidas.

| Método | Descripción |
|--------|-------------|
| `getMatchResultsByGameId(gameId)` | Resultados de una partida |
| `getMatchResultsByWinnerId(winnerId)` | Victorias de un jugador |
| `getMatchResultsByLoserId(loserId)` | Derrotas de un jugador |
| `getMatchResultById(id)` | Resultado por ID |
| `createMatchResult(dto)` | Crea nuevo resultado |

### 7.16 Efectos de Trainer

**Strategy Pattern**: Cada tipo de carta Trainer tiene su propia estrategia.

#### TrainerEffectStrategy (interfaz)
```java
void apply(GameStateEntity game, PlayerStateEntity player, ActiveCardEntity card, CardDTO cardDef);
```

#### Implementaciones:

| Clase | Efecto |
|-------|--------|
| `ItemEffectStrategy` | Descarta la carta al discard pile |
| `SupporterEffectStrategy` | Descarta + marca `supporterPlayedThisTurn=true` (1 por turno) |
| `StadiumEffectStrategy` | Reemplaza el estadio activo. El estadio anterior va al discard |

#### TrainerEffectRegistry
- Mapa `defaults` con estrategias por defecto para ITEM, SUPPORTER, STADIUM
- Mapa `cardSpecific` para estrategias personalizadas por carta
- `getStrategy(cardDef)`: busca primero en cardSpecific, luego en defaults por effectType

### 7.17 Validaciones

#### MoveValidator
**Ubicación**: `services/validation/MoveValidator.java`  
**Propósito**: Validación server-side de todos los movimientos del juego.

| Método | Descripción |
|--------|-------------|
| `validate(game, userId, requiredPhase)` | Fachada: turno + fase |
| `validateTurnOwnership(game, userId)` | ¿Es su turno? |
| `validatePhasePermission(game, requiredPhase)` | ¿Está en la fase correcta? |
| `validateResources(activePokemon, requiredAmount)` | ¿Tiene suficiente energía? |
| `validatePlayBasicPokemon(game, player, stage, toActive)` | ¿Es Básico? ¿Hay espacio en activo/banca? |
| `validateAttachEnergy(player)` | ¿Ya adjuntó energía este turno? (max 1) |
| `validateEvolve(game, target, stage)` | ¿El objetivo es válido para evolucionar? |
| `validateRetreat(player, activePokemon, retreatCost)` | ¿Puede retirarse? (no paralizado, suficiente energía, hay banca) |
| `validateTrainerCard(player, isSupporter)` | ¿Ya jugó Supporter este turno? |
| `validateToolPlay(player, targetPokemon)` | ¿Ya tiene herramienta equipada? (max 1) |
| `validateAttack(activePokemon, requiredEnergyCost)` | ¿Puede atacar? (no dormido/paralizado, energía suficiente) |
| `validateEnergyCost(activePokemon, requiredCost)` | Validación específica por tipo de energía |

**Normalización de tipos de energía**: ELECTRIC → LIGHTNING, DARKNESS → DARK, COLORLESS → cualquier tipo sobrante.

#### DeckValidator
**Ubicación**: `services/validation/DeckValidator.java`  
**Propósito**: Validación de reglas de construcción de mazos.

| Método | Descripción |
|--------|-------------|
| `validate(deck)` | Fachada: ejecuta todas las validaciones |
| `validateDeckSize(deck)` | Exactamente 60 cartas |
| `validateBasicPokemon(deck)` | Mínimo 1 Pokémon Básico |
| `validateCardCopies(deck)` | Máximo 4 copias por carta (excepto energía básica) |
| `validateAceSpec(deck)` | Máximo 1 carta ACE SPEC |

---

## 8. Controladores REST

### AuthController (`/api/auth`)
| Endpoint | Método | Descripción |
|----------|--------|-------------|
| `POST /register` | `register()` | Crea usuario + tokens |
| `POST /login` | `login()` | Autenticación + tokens |
| `POST /refresh` | `refresh()` | Refresca access token |
| `POST /validate` | `validate()` | Valida JWT |

### CardController (`/api/cards`)
| Endpoint | Método | Descripción |
|----------|--------|-------------|
| `GET /` | `getAll()` | Todas las cartas |
| `GET /paginated` | `getAllCards()` | Con paginación opcional |
| `GET /{id}` | `getCard()` | Carta por ID |
| `GET /type/{superType}` | `getCardsBySuperType()` | Por tipo (POKEMON/TRAINER/ENERGY) |
| `GET /search` | `searchCards()` | Búsqueda con filtros |
| `POST /` | `createCard()` | Crear carta manual |

### DeckController (`/api/decks`)
| Endpoint | Método | Descripción |
|----------|--------|-------------|
| `POST /` | `createDeck()` | Crear mazo |
| `GET /` | `getDecks()` | Mazos por userId |
| `GET /{id}` | `getDeckById()` | Mazo por ID |
| `PUT /{id}` | `updateDeck()` | Actualizar mazo |
| `DELETE /{id}` | `deleteDeck()` | Eliminar mazo |

### GameController (`/api/games`)
| Endpoint | Método | Descripción |
|----------|--------|-------------|
| `POST /` | `createGame()` | Crear partida |
| `POST /{gameId}/join` | `joinGame()` | Unirse a partida |
| `GET /{gameId}` | `getGame()` | Estado de partida |
| `POST /{gameId}/start` | `startGame()` | Iniciar primer turno |
| `POST /{gameId}/moves/draw` | `drawCard()` | Robar carta |
| `POST /{gameId}/moves/play` | `playCard()` | Jugar carta |
| `POST /{gameId}/moves/attack` | `attack()` | Atacar |
| `POST /{gameId}/moves/switch` | `switchPokemon()` | Retirar Pokémon |
| `POST /{gameId}/concede` | `concede()` | Rendirse |
| `GET /{gameId}/history` | `getHistory()` | Historial |
| `GET /lobby` | `getLobbyRooms()` | Salas disponibles |
| `POST /{gameId}/leave` | `leaveGame()` | Abandonar sala |
| `POST /{gameId}/set-deck` | `setDeck()` | Asignar mazo |
| `DELETE /{gameId}` | `cancelGame()` | Cancelar partida |

### Otros controladores
- **UserController**: CRUD de usuarios
- **UserProfileController**: Perfil de usuario
- **FriendController**: Amistades (enviar/aceptar/rechazar)
- **MatchResultController**: Resultados por ganador/perdedor
- **GameLogController**: Logs por partida/jugador
- **PingController**: Health check

---

## 9. WebSocket

### GameWebSocketController
**Propósito**: Controlador STOMP para acciones en tiempo real de la partida.

| Mapping | Método | Descripción |
|---------|--------|-------------|
| `/game.join` | `joinGame()` | Registra sesión WS, envía estado |
| `/game.start` | `startGame()` | Inicia primer turno |
| `/game.draw` | `drawCard()` | Roba carta |
| `/game.play` | `playCard()` | Juega carta |
| `/game.attack` | `attack()` | Ataca, verifica fin de partida |
| `/game.promote` | `promoteBench()` | Promueve de banca |
| `/game.retreat` | `retreat()` | Retiro |
| `/game.endTurn` | `endTurn()` | Termina turno |
| `/game.concede` | `concede()` | Rendición |
| `/game.chat` | `chat()` | Chat en partida |

### GameBroadcastManager
- `registerSession(sessionId, gameId, userId)`: Asocia sesión WS con jugador
- `broadcastWithFog(gameId, state, eventType)`: Envía estado a cada jugador con niebla de guerra
- `broadcastGameOver(gameId, result, reason)`: Fin de partida a todos
- `broadcastChat(gameId, message)`: Mensaje de chat
- `broadcastLog(gameId, description)`: Log de combate

### FogOfWarFilter
**Propósito**: Oculta información privada del oponente (niebla de guerra).

**Reglas**:
- Mano propia: visible completa
- Mano del oponente: solo `instanceId` visible, datos vacíos
- Mazo del oponente: lista vacía
- Premios del oponente: lista vacía
- Activo y banca del oponente: visibles (información pública)

### GameSessionManager
- Gestiona sesiones WebSocket por jugador y partida
- Permite recuperar sessionId a partir de userId + gameId

### TurnTimeoutTask
- Ejecuta timeout de turno (30 segundos)
- Si el jugador no acciona, se fuerza `handleTimeout()`

---

## 10. Configuraciones

### Seguridad (SecurityConfig)
- OAuth2 Resource Server con JWT
- Filtro `JwtAuthFilter` que extrae y valida el token
- Endpoints públicos: `/api/auth/**`, `/api/cards/**`, `/ws/**`
- CSRF deshabilitado para API REST

### WebSocket (WebSocketConfig)
- STOMP sobre SockJS
- Prefijo `/ws`
- Topic: `/topic/game/{id}`
- Cola personal: `/queue/game-state`
- Errores: `/queue/errors`

### Base de Datos
- **Dev**: H2 en memoria (`jdbc:h2:mem:test`), `ddl-auto=create-drop`
- **Prod**: PostgreSQL
- Consola H2 en `/h2-console`

### Async (AsyncConfig)
- `catalogSyncExecutor`: Thread pool para sync de catálogo (2 hilos)

### SeedDataLoader
- Carga datos iniciales opcionales al iniciar la app

---

## 11. Testing

**Framework**: JUnit 5 + Mockito  
**Configuración**: `@ExtendWith(MockitoExtension.class)`, sin `@SpringBootTest` en unit tests  
**Cobertura**: JaCoCo (target 80% línea, archivos en `.code_quality/`)

### Patrón de tests
```java
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ServiceXTest {
    @Mock private RepositoryA repositoryA;
    @Mock private ServiceB serviceB;
    // ... otros mocks
    
    private ServiceX serviceX;  // NO @InjectMocks, se instancia manualmente
    
    @BeforeEach
    void setUp() {
        serviceX = new ServiceX(repositoryA, serviceB, ...);
        // Stubs generales con lenient()
    }
    
    @Test
    void method_normalFlow() {
        // Given: stub específico
        // When: llamar al método
        // Then: assert + verify
    }
    
    @Test
    void method_throwsException_whenX() {
        // Given: setup que causa error
        // Then: assertThrows(ClaseException.class, () -> metodo(...))
    }
}
```

### Tests clave:

| Test | Archivo | Propósito |
|------|---------|-----------|
| GameServiceTest | `services/game/GameServiceTest.java` | Creación, unión, rendición, cancelación, validación de mazos |
| GameSetupServiceTest | `services/game/GameSetupServiceTest.java` | Setup completo, mulligan, robo, premios, selección de primer jugador |
| TurnServiceTest | `services/game/TurnServiceTest.java` | FSM del turno, robo, estados (poison/burn/sleep/paralyze), timeout |
| MainActionServiceTest | `services/game/MainActionServiceTest.java` | Jugar básico, adjuntar energía, evolucionar, Trainer, declarar ataque |
| AttackServiceTest | `services/game/AttackServiceTest.java` | Delegación al pipeline |
| AttackPipelineTest | `services/game/attack/AttackPipelineTest.java` | Pipeline completo y cada step |
| DamageCalculationServiceTest | `services/game/DamageCalculationServiceTest.java` | Cálculo con debilidad/resistencia/modificadores |
| PokemonSwitchServiceTest | `services/game/PokemonSwitchServiceTest.java` | Retiro y promoción |
| VictoryConditionServiceTest | `services/game/VictoryConditionServiceTest.java` | PRIZE_OUT, DECK_OUT, BENCH_OUT, muerte súbita |
| GameEngineFacadeTest | `services/game/GameEngineFacadeTest.java` | Fachada delega correctamente a cada servicio |
| DeckValidatorTest | `services/validation/DeckValidatorTest.java` | Tamaño 60, copias, Pokémon básico, ACE SPEC |
| MoveValidatorTest | `services/validation/MoveValidatorTest.java` | Validaciones de movimientos |
| CardServiceImplementationTest | `services/card/CardServiceImplementationTest.java` | CRUD de cartas, cache |
| CardSyncServiceTest | `services/card/CardSyncServiceTest.java` | Sync desde API externa |
| AuthServiceTest | `services/auth/AuthServiceTest.java` | Registro, login, bloqueo, refresh |
| GameWebSocketControllerTest | `websockets/controller/GameWebSocketControllerTest.java` | Endpoints WS |
| FogOfWarFilterTest | `websockets/filter/FogOfWarFilterTest.java` | Niebla de guerra |
| TurnTimeoutTaskTest | `websockets/timeout/TurnTimeoutTaskTest.java` | Timeout automático |
| **Integración** | | |
| GameIntegrationTest | `services/game/GameIntegrationTest.java` | Flujo completo de partida |
| FullMatchIntegrationTest | `services/game/FullMatchIntegrationTest.java` | Partida completa multiplayer |
| KnockoutIntegrationTest | `services/game/KnockoutIntegrationTest.java` | Escenarios de KO |
| EvolutionIntegrationTest | `services/game/EvolutionIntegrationTest.java` | Evoluciones |
| MulliganIntegrationTest | `services/game/MulliganIntegrationTest.java` | Mulligan |
| VictoryIntegrationTest | `services/game/VictoryIntegrationTest.java` | Condiciones de victoria |

### Tests de Steps (cada AttackStep)
Cada step del pipeline tiene su propio test:
- `FirstTurnAttackBlockStepTest`
- `EnergyValidationStepTest`
- `ConfusionCheckStepTest`
- `TargetSelectionStepTest`
- `PreAttackEffectStepTest`
- `DamageCalculationStepTest`
- `PostDamageEffectStepTest`
- `KnockoutResolutionStepTest`

### Tests de Efectos
- `TrainerEffectStrategyTest`: Estrategia ITEM, SUPPORTER, STADIUM
- `TrainerEffectRegistryTest`: Registro y resolución de estrategias

---

## 12. Glosario Rápido

| Término | Significado |
|---------|-------------|
| **Active Pokémon** | Pokémon en juego que puede atacar/recibir daño |
| **Bench** | Banca: hasta 5 Pokémon de reserva |
| **Prize Cards** | Cartas de premio (6 iniciales). Se toman al hacer KO |
| **Damage Counters** | 1 counter = 10 HP de daño |
| **Mulligan** | Si no hay Pokémon Básico en mano inicial, se re-roba |
| **Retreat** | Retiro: cambiar Pokémon activo por uno de la banca (cuesta energía) |
| **Stage** | Etapa evolutiva: BASIC → Stage 1 → Stage 2 |
| **Fog of War** | Niebla de guerra: oculta mano/deck/premios del oponente |
| **ACE SPEC** | Carta especial (máximo 1 por mazo) |
| **Tool** | Herramienta: carta Trainer que se equipa a un Pokémon |
| **Stadium** | Carta de estadio con efecto global (reemplazable) |
| **Supporter** | Carta de entrenador (1 por turno) |
| **JWT** | JSON Web Token para autenticación |
| **STOMP** | Protocolo de mensajería sobre WebSocket |

---

## Referencias a archivos del proyecto

| Archivo | Propósito |
|---------|-----------|
| `BE/SDD.md` | Especificaciones SDD (Spec-Driven Development) |
| `BE/AGENTS.md` | Arquitectura del sistema (desde raíz del repo) |
| `BE/pom.xml` | Build Maven con Spring Boot 3.4.3, JaCoCo, Checkstyle, PMD |
| `BE/agents/decisions.md` | Decisiones arquitectónicas (ADRs) |
| `BE/docs/GAME_ENGINE_SPEC.md` | Especificaciones del motor de juego |
| `FE/AGENTS.md` | Convenciones del frontend (Angular) |
