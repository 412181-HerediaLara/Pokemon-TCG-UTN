# BACKEND SPECIFICATION-DRIVEN DEVELOPMENT (SDD) DOCUMENT
## Pokémon TCG Clone - TPI Programación 3

This document serves as the authoritative backend specification guide under the **Spec-Driven Development (SDD)** methodology. It establishes executable specifications that drive implementation, validation, and evolution of the backend system. Respects the architecture defined in `AGENTS.md` and serves as a binding contract between requirements and code.

---

## 1. FUNDAMENTAL SDD PRINCIPLES

### 1.1 Core Philosophy
- **Specification as Code**: Specifications are executable, versionable, and auditable artifacts.
- **Single Source of Truth**: `AGENTS.md` defines architecture; this document defines verifiable behaviors.
- **Test-First Mindset**: All functionality must be specified as tests before implementation.
- **Bidirectional Traceability**: Each requirement points to tests and code; each line of code points to requirements.

### 1.2 Specification Convention
```
[SPEC-XXX] Specification Description
├─ Context: Initial situation / Preconditions
├─ Action: Expected behavior
├─ Result: Post-action verifiable state
├─ Tests: `TestClass.java:lineNumber`
├─ Implementation: `Class.java:lineNumber`
└─ Status: [DESIGN | IN PROGRESS | COMPLETED | VALIDATED]
```

---

## 2. AUTHENTICATION AND USER MANAGEMENT SPECIFICATIONS

### [SPEC-AUTH-001] User Registration
- **Context**: New user accesses registration screen
- **Action**: Provides `username`, `email`, `password` valid inputs and presses "Register"
- **Result**: 
  - `User` entity created with unique `id` (UUID), `passwordHash` encrypted (BCrypt)
  - Returns HTTP 201 and valid JWT token (24h validity)
  - Confirmation email sent (optional in MVP)
- **Preconditions**:
  - Email does not exist in database
  - Password meets: ≥8 chars, 1 uppercase, 1 number
  - Username unique and ≤20 alphanumeric characters
- **Tests**: `UserControllerTest.java:45`, `UserServiceTest.java:102`
- **Implementation**: `UserService.register()`, `UserController.registerUser()`
- **Status**: DESIGN

### [SPEC-AUTH-002] Email/Password Authentication
- **Context**: Existing user attempts login
- **Action**: Provides `email` and `password` in login form
- **Result**:
  - Backend validates passwordHash against plaintext password
  - Returns JWT with claims: `userId`, `username`, `iat`, `exp`
  - Updates `lastLoginAt` timestamp in database
- **Preconditions**:
  - User exists in database
  - Password matches passwordHash
- **Tests**: `AuthServiceTest.java:78`
- **Implementation**: `AuthService.authenticate()`, `JwtTokenProvider.generateToken()`
- **Status**: DESIGN

### [SPEC-AUTH-003] JWT Token Validation
- **Context**: Client sends request with header `Authorization: Bearer <token>`
- **Action**: Backend intercepts request and validates JWT
- **Result**:
  - If valid: Injects `userId` into security context
  - If invalid/expired: Returns HTTP 401, rejects request
- **Preconditions**:
  - Token is not expired
  - Signature is valid with server's secret key
- **Tests**: `JwtValidationTest.java:34`
- **Implementation**: `JwtAuthenticationFilter.doFilter()`
- **Status**: DESIGN

---

## 3. DECK MANAGEMENT SPECIFICATIONS

### [SPEC-DECK-001] Create New Deck
- **Context**: Authenticated user accesses "Create Deck"
- **Action**: Provides `name` and selects 60 cards from catalog
- **Result**:
  - `Deck` created with unique `id`, `userId` of owner
  - `staticCardIds` contains exactly 60 card IDs
  - HTTP 201 response with `deckId` and metadata
- **Preconditions**:
  - User is authenticated (valid JWT)
  - 60 cards selected (client + server validation)
  - Maximum 4 copies of each card (except basic Pokémon)
  - Minimum 1 Basic Pokémon
- **Tests**: `DeckServiceTest.java:120`, `DeckValidatorTest.java:45`
- **Implementation**: `DeckService.createDeck()`, `DeckValidator.validate()`
- **Status**: DESIGN

### [SPEC-DECK-002] List User Decks
- **Context**: Authenticated user opens "My Decks" section
- **Action**: Frontend requests `GET /api/decks?userId={userId}`
- **Result**:
  - Returns JSON array of all user's decks
  - Each deck includes: `id`, `name`, `cardCount`, `createdAt`, `updatedAt`
  - Sorted by `updatedAt` descending
- **Tests**: `DeckControllerTest.java:67`
- **Implementation**: `DeckService.getDecksByUserId()`, `DeckMapper.toDTO()`
- **Status**: DESIGN

### [SPEC-DECK-003] Edit Existing Deck
- **Context**: User attempts to modify existing deck
- **Action**: Sends PUT with new 60 cards
- **Result**:
  - If owner: `staticCardIds` updated, HTTP 200
  - If NOT owner: HTTP 403 Forbidden
- **Preconditions**:
  - User is deck owner
  - Deck is not being used in active game
  - 60 valid cards provided
- **Tests**: `DeckServiceTest.java:189`
- **Implementation**: `DeckService.updateDeck()`
- **Status**: DESIGN

### [SPEC-DECK-004] Delete Deck
- **Context**: User attempts to delete a deck
- **Action**: Sends DELETE `/api/decks/{deckId}`
- **Result**:
  - If owner and not in use: HTTP 204 No Content
  - Record physically deleted from database
- **Preconditions**:
  - User is deck owner
  - Deck is not being used in active game
- **Tests**: `DeckServiceTest.java:210`
- **Implementation**: `DeckService.deleteDeck()`
- **Status**: DESIGN

---

## 4. GAME LIFECYCLE SPECIFICATIONS

### [SPEC-GAME-001] Create Game (Matchmaking)
- **Context**: User A clicks "Find Opponent" with selected deck
- **Action**: System enters waiting state or pairs with User B
- **Result**:
  - `GameState` created with unique `gameId` (UUID)
  - `phase` = `AWAITING_PLAYERS`
  - `PlayerState` created for User A with `playerId` (session UUID)
  - Invitation URL generated or notification sent to opponent
- **Preconditions**:
  - User is authenticated
  - Valid deck selected
  - Opponent in queue or online matchmaking available
- **Tests**: `GameServiceTest.java:78`, `MatchmakingServiceTest.java:45`
- **Implementation**: `GameService.createGame()`, `MatchmakingService.enqueue()`
- **Status**: DESIGN

### [SPEC-GAME-002] Join Game
- **Context**: User B accesses with invitation token or accepts notification
- **Action**: Joins existing `GameState` with their deck
- **Result**:
  - Second `PlayerState` created in `GameState.players` map
  - System transitions to `SETUP` phase
  - Both players receive initial state via WebSocket
- **Preconditions**:
  - Invitation valid and not expired
  - User B has deck selected
  - `GameState.phase` == `AWAITING_PLAYERS`
- **Tests**: `GameServiceTest.java:112`
- **Implementation**: `GameService.joinGame()`
- **Status**: DESIGN

### [SPEC-GAME-003] SETUP Phase (Initialization)
- **Context**: Both players connected in `GameState`
- **Action**: Automated system executes:
  1. Shuffles both decks (`Collections.shuffle(deckCardIds)`)
  2. Draws 7 initial cards for each player
  3. Validates **Mulligan Rule**: Minimum 1 Basic Pokémon?
     - NO → Returns cards, reshuffles, draws 7 again
     - YES → Continues
  4. Places 6 prize cards (first, second, etc.)
  5. Randomly selects starting player
  6. Transitions to `GamePhase.ACTIVE_PLAY`, `TurnPhase.DRAW_CARD`
- **Result**:
  - Both `PlayerState` instances have: `hand` (7 cards), `deckCardIds` (53 remaining), `prizeCardIds` (6), `activePokemon` = null, `bench` = []
  - Both receive encrypted initial state (private hand, hidden deck)
- **Tests**: `GameSetupServiceTest.java:67`, `MulliganRuleTest.java:34`
- **Implementation**: `GameSetupService.executeSETUP()`, `MulliganRule.apply()`
- **Status**: DESIGN

### [SPEC-GAME-004] DRAW_CARD Phase (Mandatory Draw)
- **Context**: Player A's turn, phase starts as `TurnPhase.DRAW_CARD`
- **Action**: Backend automatically injects 1 card from deck top to hand
- **Result**:
  - `deckCardIds.size()` decreases by 1
  - `hand.size()` increases by 1
  - `ActiveCard` created with unique `instanceId`
  - Transitions to `TurnPhase.MAIN_ACTION`
- **Preconditions**:
  - `deckCardIds` is not empty
- **Alternative Result (Automatic Loss)**:
  - If `deckCardIds` empty → `GamePhase.FINISHED`, Player A loses by deck depletion
- **Tests**: `DrawPhaseTest.java:45`
- **Implementation**: `TurnService.executeDRAW_CARD()`, `EmptyDeckRule.apply()`
- **Status**: DESIGN

### [SPEC-GAME-005] MAIN_ACTION Phase (Main Phase)
- **Context**: Player A's turn, in `TurnPhase.MAIN_ACTION`
- **Action**: Player A can perform N-actions in free sequence:
  1. **Place Energy** (maximum 1 per turn):
     - Selects 1 `EnergyCard` from hand
     - Target: `activePokemon` or 1 `ActiveCard` in `bench`
     - `attachedEnergyCount` incremented
  2. **Play Basic Pokémon** to bench:
     - Selects basic `PokemonCard` from hand
     - Creates `ActiveCard` and adds to `bench` (max 5)
  3. **Evolve** Pokémon in bench or active:
     - Selects stage 1/2 `PokemonCard` from hand
     - Finds predecessor in `bench` or `activePokemon`
     - Replaces predecessor (retains damage and energy)
  4. **Use Trainer Card**:
     - Applies immediate effect (`ITEM`, `SUPPORTER`, `STADIUM`)
     - Sends card to `discardPile`
  5. **Declare Attack**:
     - Confirms intention to attack
     - Transitions to `TurnPhase.ATTACK_EXECUTION`
- **Result**: Mutable state of `PlayerState` maintained on server
- **Preconditions**:
  - `activePokemon` not null (to declare attack)
  - Actions executed without violating game rules
- **Tests**: `MainActionPhaseTest.java:89`, `EnergyPlacementTest.java:56`
- **Implementation**: `MainActionService.executeAction()`, `EnergyPlacementRule.validate()`
- **Status**: DESIGN

### [SPEC-GAME-006] ATTACK_EXECUTION Phase (Attack)
- **Context**: Player A declares attack with `activePokemon`
- **Action**: 
  1. Selects 1 `Attack` from `activePokemon`
  2. Validates energy costs: `attachedEnergyCount` ≥ sum(`energyCost.values()`)
  3. Calculates base damage + modifiers
  4. Applies damage to opponent's `activePokemon` (increases `damageCounters`)
  5. Resolves attack's secondary effects (`text` field)
  6. Transitions to `TurnPhase.BETWEEN_TURNS`
- **Result**:
  - Opponent's `damageCounters` increases
  - If `hp - (damageCounters * 10) ≤ 0` → Pokémon defeated, moves to `discardPile`, next bench replaces
  - If all opponent's Pokémon defeated → `GamePhase.FINISHED`, Player A wins
- **Preconditions**:
  - `activePokemon` is Pokémon (not Trainer/Energy)
  - Energy costs satisfied
- **Tests**: `AttackExecutionTest.java:123`, `DamageCalculationTest.java:78`
- **Implementation**: `AttackService.executeAttack()`, `DamageCalculator.calculate()`
- **Status**: DESIGN

### [SPEC-GAME-007] BETWEEN_TURNS Phase (Between Turns)
- **Context**: Player A's turn ends after attack
- **Action**: Backend automatically processes:
  1. Applies active status conditions:
     - `POISONED`: +10 damage at end of owner's turn
     - `BURNED`: +20 damage at end of owner's turn
     - `CONFUSED`: 50% chance unable to attack next turn
     - etc.
  2. Decrements temporary effect counters (e.g., "Paralyzed for 2 turns")
  3. Yields turn: `turnPlayerId` = opponent's ID
  4. Transitions to `TurnPhase.DRAW_CARD`
  5. Updates `turnExpiresAt` (now + 2-minute timeout)
- **Result**: Automatic turn change without manual intervention
- **Tests**: `StatusConditionTest.java:145`, `TurnTransitionTest.java:67`
- **Implementation**: `StatusConditionService.processEndOfTurn()`, `TurnService.transitionTurn()`
- **Status**: DESIGN

### [SPEC-GAME-008] Switch Active Pokémon
- **Context**: During `TurnPhase.MAIN_ACTION`, player wants to retreat `activePokemon`
- **Action**: 
  1. Selects Pokémon in `bench` to promote
  2. Pays retreat cost (`retreatCost` colorless energy) from `attachedEnergyCount`
  3. Previous Pokémon goes to `bench` or discard if no space
- **Result**:
  - New `activePokemon` configured
  - `attachedEnergyCount` reduced
- **Preconditions**:
  - `bench` is not empty
  - Sufficient energy to pay `retreatCost`
- **Tests**: `PokemonSwitchTest.java:78`
- **Implementation**: `PokemonSwitchService.switchPokemon()`
- **Status**: DESIGN

---

## 5. PERSISTENCE AND CACHING SPECIFICATIONS

### [SPEC-PERSISTENCE-001] Card Catalog Load (pokemontcg.io)
- **Context**: Application startup
- **Action**: Backend executes `CardSyncService.syncFromAPI()` against `https://api.pokemontcg.io/v2/cards`
- **Result**:
  - N cards fetched in JSON format
  - Transformed to `PokemonCard`, `TrainerCard`, `EnergyCard` per `supertype`
  - Cached in Caffeine with 12-hour TTL
  - Replicated in database (PostgreSQL) for fallback
- **Preconditions**:
  - External API is accessible
  - Local cache is empty or expired
- **Tests**: `CardSyncServiceTest.java:34`
- **Implementation**: `CardSyncService.syncFromAPI()`, `CardCacheManager.populate()`
- **Status**: DESIGN

### [SPEC-PERSISTENCE-002] GameState Serialization to JSONB
- **Context**: Game in progress, critical event occurs (disconnection, timeout)
- **Action**: Backend serializes `GameState` to JSON and saves to JSONB column of `game_sessions` table
- **Result**:
  - State fully recoverable after reconnection
  - Complete auditability of moves
- **Tests**: `GameStatePersistenceTest.java:56`
- **Implementation**: `GameStateRepository.save()`, `GameStateMapper.toJson()`
- **Status**: DESIGN

### [SPEC-PERSISTENCE-003] Game Recovery After Disconnection
- **Context**: Player reconnects to previous game
- **Action**: 
  1. Client sends `gameId` on new WebSocket
  2. Backend queries `game_sessions` table
  3. Deserializes JSONB to `GameState` in memory
  4. Validates integrity (checksums, timestamps)
  5. Returns current state to client
- **Result**: Game continues from last persisted state
- **Tests**: `GameRecoveryTest.java:89`
- **Implementation**: `GameRecoveryService.recover()`, `GameStateMapper.fromJson()`
- **Status**: DESIGN

---

## 6. REAL-TIME COMMUNICATION (WebSocket) SPECIFICATIONS

### [SPEC-REALTIME-001] Authenticated WebSocket Connection
- **Context**: Client attempts WebSocket connection
- **Action**: Sends `Authorization: Bearer <JWT>` header in handshake
- **Result**:
  - If valid: Connection accepted, WebSocket session created
  - If invalid: Connection rejected, HTTP 401
- **Tests**: `WebSocketAuthTest.java:45`
- **Implementation**: `WebSocketConfig.configureClientInboundChannel()`
- **Status**: DESIGN

### [SPEC-REALTIME-002] Game State Broadcast
- **Context**: Game event occurs (attack, Pokémon switch, etc.)
- **Action**: Backend publishes state change to both players via WebSocket
- **Result**:
  - Both clients receive JSON payload with updated state
  - UI automatically re-renders (observable state)
- **Format**: `{ "type": "GAME_STATE_UPDATE", "payload": {...GameState...}, "timestamp": "ISO8601" }`
- **Tests**: `WebSocketBroadcastTest.java:67`
- **Implementation**: `GameEventPublisher.publishStateChange()`, `StompTemplate.convertAndSendToUser()`
- **Status**: DESIGN

### [SPEC-REALTIME-003] Turn Timeout (2 minutes)
- **Context**: Active player takes no action for 2 minutes
- **Action**: 
  1. Backend monitors `turnExpiresAt`
  2. When `Instant.now() ≥ turnExpiresAt` → trigger auto-skip
  3. If in `MAIN_ACTION` → auto-skip to `ATTACK_EXECUTION`
  4. If in `ATTACK_EXECUTION` → skip attack, transition to `BETWEEN_TURNS`
- **Result**: Game advances automatically, prevents deadlocks
- **Tests**: `TurnTimeoutTest.java:78`
- **Implementation**: `ScheduledExecutorService.schedule()` with `TurnTimeoutTask.run()`
- **Status**: DESIGN

---

## 7. VALIDATION AND GAME RULES SPECIFICATIONS

### [SPEC-RULES-001] Card Copy Limit
- **Context**: User attempts to add 5th copy of a `Card` to deck
- **Action**: `DeckValidator.validate()` checks `staticCardIds`
- **Result**:
  - If card is "Basic Pokémon" → no limit (special logic)
  - Otherwise → maximum 4 copies allowed
  - If violated → error, cannot add
- **Tests**: `DeckValidatorTest.java:89`, `CardCopyLimitTest.java:45`
- **Implementation**: `DeckValidator.validateCardCopies()`
- **Status**: DESIGN

### [SPEC-RULES-002] Deck Size Exactness (60 Cards)
- **Context**: User creates/edits deck
- **Action**: `DeckValidator.validate()` checks `staticCardIds.size()`
- **Result**:
  - If `size != 60` → error "Deck must have exactly 60 cards"
  - If `size == 60` → valid
- **Tests**: `DeckValidatorTest.java:112`
- **Implementation**: `DeckValidator.validateDeckSize()`
- **Status**: DESIGN

### [SPEC-RULES-003] Minimum 1 Basic Pokémon
- **Context**: User creates deck or during Mulligan
- **Action**: Validator checks for minimum 1 `PokemonCard` with `stage == "BASIC"`
- **Result**:
  - If absent → error or auto-apply Mulligan
- **Tests**: `BasicPokemonRuleTest.java:56`
- **Implementation**: `DeckValidator.validateBasicPokemon()`, `MulliganRule.apply()`
- **Status**: DESIGN

### [SPEC-RULES-004] Damage Calculation with Modifiers
- **Context**: Pokémon A attacks with modifiers
- **Action**: `DamageCalculator.calculate()` applies:
  1. `baseDamage` from attack
  2. Type weakness/resistance multipliers
  3. Active Trainer Card effects (e.g., +30 damage)
  4. Defending Pokémon special defenses
- **Result**: `finalDamage = baseDamage * typeModifier * trainerModifier * defenseModifier`
- **Preconditions**:
  - Both Pokémon have defined types
  - Applicable Trainer Cards in effect
- **Tests**: `DamageCalculationTest.java:134`, `WeaknessResistanceTest.java:78`
- **Implementation**: `DamageCalculator.calculate()`
- **Status**: DESIGN

### [SPEC-RULES-005] Attack Secondary Effect Resolution
- **Context**: Attack has `text` field with description (e.g., "Inflict poison")
- **Action**: System parses `text` and applies effects:
  - Status conditions (Poison, Burn, Sleep, etc.)
  - Additional damage/healing
  - Energy effects (steal energy, etc.)
- **Result**: Defending Pokémon state updated
- **Tests**: `AttackEffectResolutionTest.java:89`
- **Implementation**: `EffectResolver.resolve()`, effect-specific processors
- **Status**: DESIGN

---

## 8. SECURITY AND AUDIT SPECIFICATIONS

### [SPEC-SECURITY-001] Private Information Encryption
- **Context**: Transmission of sensitive data (opponent's hand, deck)
- **Action**: Backend encrypts values before sending via WebSocket
- **Result**:
  - Opponent's hand invisible (only card back shown)
  - Deck completely opaque (count only)
  - Only owner sees full details
- **Implementation**: `EncryptionService.encrypt()` with AES-256
- **Status**: DESIGN

### [SPEC-SECURITY-002] Server-Side Move Validation
- **Context**: Client sends game action (attack, place energy)
- **Action**: Backend validates:
  - Is it player's turn?
  - Is action allowed in current phase?
  - Does player have required resources?
  - Does move comply with game rules?
- **Result**:
  - If validation fails → reject move, don't modify state
  - If passes → apply move
- **Tests**: `MoveValidationTest.java:145`
- **Implementation**: `MoveValidator.validate()`
- **Status**: DESIGN

### [SPEC-SECURITY-003] Move Audit Logging
- **Context**: Every game action must be loggable
- **Action**: `AuditService.log()` records:
  - timestamp, playerId, gameId, action, parameters, result
- **Result**:
  - `game_audit_log` table maintains complete history
  - Cheating detection possible
- **Tests**: `AuditLoggingTest.java:67`
- **Implementation**: `AuditService.logAction()`
- **Status**: DESIGN

---

## 9. TRACEABILITY MATRIX

| Specification | Test | Implementation | Status |
|---|---|---|---|
| SPEC-AUTH-001 | UserControllerTest.java:45 | UserService.java:102 | DESIGN |
| SPEC-AUTH-002 | AuthServiceTest.java:78 | AuthService.java:134 | DESIGN |
| SPEC-AUTH-003 | JwtValidationTest.java:34 | JwtAuthenticationFilter.java:56 | DESIGN |
| SPEC-DECK-001 | DeckServiceTest.java:120 | DeckService.java:187 | DESIGN |
| SPEC-DECK-002 | DeckControllerTest.java:67 | DeckService.java:245 | DESIGN |
| SPEC-DECK-003 | DeckServiceTest.java:189 | DeckService.java:267 | DESIGN |
| SPEC-DECK-004 | DeckServiceTest.java:210 | DeckService.java:298 | DESIGN |
| SPEC-GAME-001 | GameServiceTest.java:78 | GameService.java:145 | DESIGN |
| SPEC-GAME-002 | GameServiceTest.java:112 | GameService.java:189 | DESIGN |
| SPEC-GAME-003 | GameSetupServiceTest.java:67 | GameSetupService.java:156 | DESIGN |
| SPEC-GAME-004 | DrawPhaseTest.java:45 | TurnService.java:234 | DESIGN |
| SPEC-GAME-005 | MainActionPhaseTest.java:89 | MainActionService.java:312 | DESIGN |
| SPEC-GAME-006 | AttackExecutionTest.java:123 | AttackService.java:478 | DESIGN |
| SPEC-GAME-007 | StatusConditionTest.java:145 | StatusConditionService.java:567 | DESIGN |
| SPEC-GAME-008 | PokemonSwitchTest.java:78 | PokemonSwitchService.java:289 | DESIGN |
| SPEC-PERSISTENCE-001 | CardSyncServiceTest.java:34 | CardSyncService.java:67 | DESIGN |
| SPEC-PERSISTENCE-002 | GameStatePersistenceTest.java:56 | GameStateRepository.java:123 | DESIGN |
| SPEC-PERSISTENCE-003 | GameRecoveryTest.java:89 | GameRecoveryService.java:198 | DESIGN |
| SPEC-REALTIME-001 | WebSocketAuthTest.java:45 | WebSocketConfig.java:78 | DESIGN |
| SPEC-REALTIME-002 | WebSocketBroadcastTest.java:67 | GameEventPublisher.java:234 | DESIGN |
| SPEC-REALTIME-003 | TurnTimeoutTest.java:78 | TurnTimeoutTask.java:145 | DESIGN |
| SPEC-RULES-001 | DeckValidatorTest.java:89 | DeckValidator.java:156 | DESIGN |
| SPEC-RULES-002 | DeckValidatorTest.java:112 | DeckValidator.java:178 | DESIGN |
| SPEC-RULES-003 | BasicPokemonRuleTest.java:56 | DeckValidator.java:201 | DESIGN |
| SPEC-RULES-004 | DamageCalculationTest.java:134 | DamageCalculator.java:289 | DESIGN |
| SPEC-RULES-005 | AttackEffectResolutionTest.java:89 | EffectResolver.java:412 | DESIGN |
| SPEC-SECURITY-001 | EncryptionServiceTest.java:45 | EncryptionService.java:167 | DESIGN |
| SPEC-SECURITY-002 | MoveValidationTest.java:145 | MoveValidator.java:334 | DESIGN |
| SPEC-SECURITY-003 | AuditLoggingTest.java:67 | AuditService.java:489 | DESIGN |

---

## 10. SPECIFICATION LIFECYCLE

```
DESIGN
  ↓ (Development begins)
IN PROGRESS
  ↓ (Tests pass, code completed)
COMPLETED
  ↓ (Code review and QA approval)
VALIDATED
  ↓ (In production, active)
DEPRECATED (if necessary)
```

---

## 11. PURPOSE AND USAGE OF THIS DOCUMENT

1. **Executable Contract**: Each specification is a contract between requirements and code.
2. **Development Guide**: Developers read this document BEFORE writing code.
3. **Test Coverage**: Each test MUST reference its specification.
4. **Quality Audit**: QA verifies implemented code satisfies specifications.
5. **Team Continuity**: New developers understand system without reading code line-by-line.

---

## 12. DOCUMENT HIERARCHY

This Backend SDD is part of the larger system specification ecosystem:
- **`AGENTS.md`**: System architecture (Classes, relationships, invariants)
- **`SDD.md`** (Backend): This document - Backend behavior specifications
- **`FE/FE.md`**: Frontend-specific requirements (UI, UX flows)
- **Test files**: Executable specifications
- **Implementation files**: Code that fulfills specifications

---

**Version**: 1.0  
**Last Updated**: 2026-05-22  
**Scope**: Backend Services (Java/Spring Boot)  
**Responsible Team**: Pokémon TCG Clone Backend  
**Methodology**: Specification-Driven Development (SDD)  
**Architectural Source of Truth**: `AGENTS.md`  
**Document Location**: `BE/SDD.md`
