# Architecture Decisions

## 1. ID Type Strategy
- `gameId`, `playerId`, `userId` → `String` with runtime UUID generation (via `UUID.randomUUID().toString()` or `@UuidGenerator`)
- All foreign key fields → `String` (never `Long`, `Integer`, or `UUID`)
- Card IDs → `String` (native from pokemontcg.io API, e.g., `"base1-4"`)

## 2. ID-Based JPA Relationships
Per AGENTS.md notation `--(ID Relación: Tipo)-->`:
- No `@OneToMany`/`@ManyToOne` for cross-entity references
- Store only primitive ID strings in the referencing entity
- Resolve references via service layer queries
- Exception: true compositions within an aggregate root (e.g., `PlayerStateEntity` → `ActiveCardEntity` via `@OneToMany` with `@Where`)

## 3. CardZone Enum + @Where for Game Zones
- `PlayerStateEntity.hand` uses `@Where(clause = "zone = 'HAND'")`
- `PlayerStateEntity.bench` uses `@Where(clause = "zone = 'BENCH'")`
- `ActiveCardEntity` stores a `CardZone` column as the discriminator
- No `orphanRemoval` on any collection (prevents accidental deletion during retreat/swap)

## 4. GameStateEntity Structure
- Two explicit `String` fields (`player1Id`, `player2Id`) instead of `Map<String, PlayerState>`
- Simplifies JPA mapping; `PlayerStateEntity` has its own table with `playerId` as PK

## 5. CardCatalogEntry as Import-Only DTO
- `dtos.external.CardCatalogEntry` mirrors the pokemontcg.io JSON response
- No corresponding entity — data is mapped into `CardEntity` hierarchy
- Nested static classes (`ApiAttack`, `ApiImages`, etc.) with `@JsonIgnoreProperties(ignoreUnknown = true)`
- Only used during initial sync; not referenced at runtime

## 6. DeckEntity + @ElementCollection for Card IDs
- `DeckEntity.staticCardIds` uses `@ElementCollection` + `@OrderColumn` + `@CollectionTable`
- No join entity — just a sorted list of primitive card ID strings
- Exactly 60 elements enforced by `DeckValidator` at the service layer

## 7. MatchResult Three-Layer Pattern
- `MatchResultEntity` (JPA persistence)
- `MatchResult` (domain model)
- `MatchResultDTO` (API response)
- `VictoryType` enum with values: `PRIZE_OUT`, `BENCH_OUT`, `DECK_OUT`, `TIMEOUT`, `CONCEDE`

## 8. CardSyncService Startup Behavior
- Runs eagerly at application startup via `@PostConstruct`
- Fetches all pages from `https://api.pokemontcg.io/v2/cards`
- Maps to `CardEntity` hierarchy (single-table inheritance with `supertype` discriminator)
- Saves to database and populates Caffeine cache
- Subsequent lookups hit cache first, then DB

## 9. External API Integration
- `RestTemplate` for synchronous HTTP calls to pokemontcg.io
- Pagination: page size 250 (API max), iterate until `count == 0`
- HP field: API returns string (e.g., `"100"`, `"N/A"`) → parsed to `int` (default 0 on parse failure)
- Energy types: API returns list of strings → mapped to first type or stored as list

## 10. Card Layer Type Hierarchy & DTO Separation
- **Strict layer separation**: DTO (API) → Domain Model (business logic) → Entity (JPA persistence)
- `CardDTO` is the unified API contract with discriminator `supertype` ('POKEMON', 'TRAINER', 'ENERGY')
- `PokemonCardDTO` extends `CardDTO` with Pokemon-specific fields: `hp`, `types` (List<String>), `stage`, `attacks` (List<AttackDTO>), `retreatCost` (List<String>), `convertedRetreatCost` (int)
- `PokemonCardDTO.attacks` uses `AttackDTO` (not domain `Attack`) to maintain DTO-Model separation
- `CardDTO.types` is `List<String>` (not singular `pokemonType`) to match domain model and support multi-type cards
- `CardDTO.retreatCost` is `int` (normalized); `PokemonCard`/`PokemonCardDTO` store as `List<String>` + `convertedRetreatCost`
- Entities use single-table inheritance with `supertype` discriminator column; IDs are `String` (native API format, e.g., "base1-4")
- Specialized repositories (`PokemonCardRepository`, `EnergyCardRepository`, `TrainerCardRepository`) extend `JpaRepository<Entity, String>`
- `ActiveCardEntity` has `CardZone zone` field (HAND, BENCH, ACTIVE) with `@Where` clauses for zone-based queries
- `CardRepository` extends `JpaSpecificationExecutor<CardEntity>` for database-level search filtering
- Service uses `ModelMapper` with explicit converters for all Entity↔Domain↔DTO transformations
- Controller injects `CardService` interface (not implementation) for loose coupling
- POST endpoint returns `SaveCardResponse` DTO with `{success, message, cardId}` instead of raw Boolean

## 11. User ID Standardization (String over UUID)
- All `userId` fields throughout the system are `String` (not `UUID`) to match JWT `sub` claim format
- `User.userId` and `UserEntity.id` both use `String` with `@UuidGenerator` at the JPA level
- JWT `sub` claim stores `userId` as string — no UUID conversion at any boundary
- `UserMapper` is a static utility class (not a Spring bean) that converts `UserEntity` ↔ `User` (domain) ↔ `UserDTO`

## 12. Authentication & JWT Strategy
- **Password hashing**: BCrypt via `BCryptPasswordEncoder` (Spring Security)
- **JWT generation**: `JwtTokenProvider` with HMAC-SHA256, configurable secret via `jwt.secret` env var
- **JWT claims**: `sub` (userId), `username`, `role` (UserRole), `iat`, `exp`
- **JWT expiration**: Configurable via `jwt.expiration` (default 24h = 86400000ms)
- **Public routes**: `/api/auth/**` (permitted in `SecurityConfig`)
- **Validation errors**: `ValidationResult` enum: `VALID`, `EXPIRED`, `INVALID_SIGNATURE`, `MALFORMED`, `UNSUPPORTED`
- **Exception handling**: `AuthenticationException` → 401 via dedicated handler in `GameExceptionHandler`
- **Security config**: `@EnableMethodSecurity` + JWT filter chain, OAuth2 Resource Server auto-configuration
- **Credentials**: env var placeholders `SPRING_SECURITY_USER_NAME`, `SPRING_SECURITY_USER_PASSWORD` for dev

## 13. Password Validation & Account Lockout
- **Password rules**: `PasswordValidator` component enforces: 8+ chars, uppercase, lowercase, digit, special char
- **Lockout mechanism**: 5 consecutive failed login attempts → 15-minute auto-lockout (`lockedUntil` field)
- **Lockout reset**: Successful login resets `failedLoginAttempts = 0` and clears `lockedUntil`
- **Lockout check**: Verified at login before password comparison (rejects with 401 if locked)

## 14. Refresh Token Rotation
- **Storage**: `RefreshTokenEntity` persisted in `refresh_token` table
- **Expiration**: 30 days (configurable via `jwt.refresh-expiration-days`)
- **Rotation**: Each refresh revokes the old token and issues a new pair (JWT + RefreshToken)
- **Revocation**: `POST /api/auth/logout` marks the active refresh token as `revoked = true`
- **Structure**: Contains `id` (PK), `userId` (FK to User), `token` (unique), `expiryDate`, `revoked` flag
- **Factory method**: `RefreshTokenEntity.create(userId, token, expirationDays)` for clean instantiation

## 15. RBAC (Role-Based Access Control)
- **Roles**: `UserRole` enum with `ADMIN`, `MODERATOR`, `PLAYER` (default for new registrations)
- **Authorization**: `@PreAuthorize` annotations on `UserController` endpoints
- **Policies**:
  - `GET /api/users` → ADMIN only
  - `GET /api/users/{id}` → ADMIN or the requesting user (via `#id == authentication.name`)
  - DELETE/PUT on other users → ADMIN only
- **Role in JWT**: `role` claim embedded during token generation; consumed by `@PreAuthorize`
- **Self-service**: Regular users can read/update their own profile (not admin-only)

## 17. Service Return Type Convention: DTOs at API Boundary
- **All** services that handle API requests return DTOs (`GameStateDTO`, `MatchResultDTO`, etc.), never JPA entities
- `AttackService.executeAttack()`, `TurnService.*()` methods that modify game state return `GameStateDTO` after internal mapping via `GenericMapper`
- `GameSetupService.executeSETUP()` returns domain `GameState` model (not a DTO) because it feeds downstream services, not the controller directly
- **Exception:** `GameService.getGameEntityById()` was **added** to return a `GameStateEntity` (JPA entity) for the `GameWebSocketController` to pass to internal service methods that operate on entities. This is a controlled violation of the DTO-only convention — the entity is never exposed at the API boundary and is only used for internal service orchestration.
- `UserService` historically returned `UserEntity` — this is a remaining gap to refactor to `UserDTO` when the auth layer is updated

## 18. Card Lookup Unification: Always Through CardService
- All card definition lookups go through `CardService.getCardById()` (cache → DB fallback), **never** directly to `CardCacheManager`
- `MainActionService` and `PokemonSwitchService` were refactored from `cardCacheManager.getCard()` (null on miss) → `cardService.getCardById().orElseThrow()` (DB fallback + proper exception)
- This ensures cache misses don't cause NPEs and all lookups have consistent error handling
- `CardCacheManager` remains an internal implementation detail of `CardService` and `CardSyncService`

## 19. StatusEffectService Removed (Orphaned)
- `StatusEffectService` operated on domain `ActiveCard` model but had no `@Service` annotation and was never injected
- Its logic was already inlined in `TurnService.processStatusEffects()` working directly on `ActiveCardEntity`
- This duplication was resolved by **deleting** `StatusEffectService`; `TurnService` now handles all between-turn status processing inline with entities
- Victory checks remain inline in both `AttackService` and `TurnService` because `VictoryConditionService` works with domain models (not entities), which would require entity-to-model conversion not worth the complexity for simple checks

## 20. Constructor Injection Only (No Field Injection)
- All services now use constructor injection with `private final` fields
- Previously 3 services (`AuthService`, `RefreshTokenService`, `GameSetupService`) used `@Autowired` field injection — migrated to constructor injection
- This ensures proper testability, immutability, and consistent style across the codebase

## 21. Input Validation: @Valid on All Controller Endpoints
- All `@RequestBody` parameters in game controllers are annotated with `@Valid`
- All game request DTOs (`CreateGameRequestDTO`, `JoinGameRequestDTO`, `GameMoveRequestDTO`, etc.) have `@NotBlank`/`@NotNull` validation annotations
- Previously only auth DTOs had validation; this was a security gap for game endpoints

## 22. GameBroadcastManager (WebSocket Infrastructure Bundling)
- Created `GameBroadcastManager` at `websockets/broadcast/GameBroadcastManager.java` to group three infrastructure dependencies: `SimpMessagingTemplate`, `FogOfWarFilter`, `GameSessionManager`
- Motivation: reduce constructor parameter count in `GameWebSocketController` from 10 to 6 (Checkstyle ParameterNumber rule: max 6)
- `GameBroadcastManager` exposes: `registerSession()`, `broadcastWithFog()`, `broadcastGameOver()`
- State updates → user-specific queues (`/queue/game-state`) with fog-of-war filtering
- Game-over events → public topic (`/topic/game/{gameId}`) unfiltered

## 23. WebSocket Unit Testing Strategy
- All WebSocket components tested with `@ExtendWith(MockitoExtension.class)` (no Spring context)
- `GameSessionManager` — pure in-memory ConcurrentHashMap logic; tested without mocks (13 tests)
- `GameEventMessage` — POJO factory method; tested without mocks (5 tests)
- `FogOfWarFilter` — operates on DTOs only; tested without mocks (9 tests)
- `GameBroadcastManager` — depends on `SimpMessagingTemplate`, `FogOfWarFilter`, `GameSessionManager`; tested with 3 mocks (6 tests)
- `GameWebSocketController` — depends on 6 services; tested with 6 mocks (14 tests)
- `TurnTimeoutTask` — depends on `GameJpaRepository`, `SimpMessagingTemplate`; tested with 2 mocks (5 tests)
- `WebSocketConfig` (STOMP + JWT interceptor) — **excluded from unit testing** per SPEC-QUALITY-001 (JaCoCo exclusion for `**/configs/**`)

## 24. JaCoCo Coverage Thresholds
- **Plugin:** `jacoco-maven-plugin 0.8.12` with `prepare-agent` + `check` goals
- **Initial thresholds (June 2026):** LINE ≥ 0.18, BRANCH ≥ 0.09
- **Target:** 0.80 (raise thresholds progressively as more tests are added)
- **Exclusions from coverage:** `**/configs/**`, `**/dtos/**`, `**/exceptions/**`, `**/domains/**`, `**/Application.class`
- **Command:** `mvn clean verify` runs tests + JaCoCo check

## 25. PingControllerTest Converted to @WebMvcTest
- `PingControllerTest` was migrated from `@SpringBootTest` (full context) to `@WebMvcTest(PingController.class)` with `@AutoConfigureMockMvc(addFilters = false)`
- Rationale: `@WebMvcTest` is faster, tests only the controller layer, follows the testing architecture convention
- `SecurityConfig` was **not** imported (removes dependency on H2ConsoleProperties bean)

## 26. GameWebSocketController Constructor Refactored
- Constructor parameter count reduced from 10 to 6 by:
  1. Moving `GameJpaRepository` lookup to `GameService.getGameEntityById()` (entity access centralized)
  2. Moving `GenericMapper` DTO conversion to `GameService.getGameState()` (existing method)
  3. Bundling `SimpMessagingTemplate` + `FogOfWarFilter` + `GameSessionManager` into `GameBroadcastManager`
- Final 6 params: `GameService`, `TurnService`, `AttackService`, `MainActionService`, `PokemonSwitchService`, `GameBroadcastManager`

## 27. Card Sync Rate Limiting and Retry
- `CardSyncService` now adds 200ms delay between API page requests (was: no delay)
- 3 retries with exponential backoff (1s, 2s, 4s) on HTTP failures (was: no retry)
- `User-Agent: pokemon-tcg-clone/1.0` header added (was: no User-Agent)
- Dedicated async executor `cardSyncTaskExecutor` with 2 threads configured

## 21. Auth Layer Implementation Decisions (from auth analysis consolidation)
- **ID Type**: All `userId` fields use `String` (not `UUID`) to match JWT `sub` claim — per Decision #11
- **Public Routes**: `/api/auth/**` must be `permitAll()` in `SecurityConfig` — currently blocked by HTTP Basic Auth bug
- **Exception Handling**: `AuthenticationException` → dedicated handler returning 401 (not 400)
- **Password Hashing**: BCrypt via `BCryptPasswordEncoder` — working correctly
- **JWT Claims**: Must include `role` (UserRole) alongside `sub`, `username`, `iat`, `exp` — currently missing `role`
- **Refresh Token**: Separate `RefreshTokenEntity` table with 30-day expiry, rotation on each use — not yet implemented
- **Account Lockout**: 5 failed attempts → 15-min lockout via `lockedUntil` + `failedLoginAttempts` fields — not yet implemented
- **Password Validation**: `PasswordValidator` component enforcing 8+ chars, upper, lower, digit, special — not yet implemented
- **Credentials**: Use env vars `SPRING_SECURITY_USER_NAME`, `SPRING_SECURITY_USER_PASSWORD` — currently hardcoded
- **OAuth2 Resource Server**: Enable for Bearer token support — currently explicitly disabled
- **CSRF**: Disable for stateless JWT API (acceptable) — currently disabled
