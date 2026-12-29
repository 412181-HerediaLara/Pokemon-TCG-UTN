# ESPECIFICACIÓN ARQUITECTÓNICA COMPLETA: PÓKEMON TCG CLONE

Este documento actúa como la única fuente de verdad (Single Source of Truth) para el diseño del sistema, estructurado bajo principios de Spec-Driven Development (SDD). Describe el núcleo de datos estático, dinámico y el comportamiento reactivo de la arquitectura cliente-servidor orientada al TPI de Programación 3.

---

## 1. CONVENCIÓN DE NOTACIÓN RELACIONAL

Para eliminar ambigüedades lógicas en agentes de inteligencia artificial y motores de mapeo, se adopta la siguiente sintaxis estricta:
* `[Clase A] --(Herencia)--> [Clase B]`: `Clase A` hereda e implementa el comportamiento de la clase abstracta o interfaz `Clase B`.
* `[Clase A] *--(Composición: 1 a N)--> [Clase B]`: `Clase A` contiene físicamente e instancía de forma mandatoria la existencia de `B`. Si `Clase A` se destruye, sus instancias de `B` asociadas perecen.
* `[Clase A] o--(Agregación: 1 a N)--> [Clase B]`: `Clase A` agrupa u organiza colecciones de referencias independientes de `B`.
* `[Clase A] --(ID Relación: Tipo)--> [Clase B]`: Desacoplamiento absoluto de infraestructura. `Clase A` almacena únicamente el identificador primitivo (`String` o `UUID`) correspondiente a `Clase B`. Quedan estrictamente prohibidas las propiedades de objetos cruzados bidireccionales de JPA para evitar recursiones en serialización y estados perezosos fuera de contexto.

---

## 2. MODELO DE DATOS ESTÁTICO (PERSISTENCIA RELACIONAL JPA)

Representa las entidades transaccionales estables indexadas en la base de datos relacional (PostgreSQL / MySQL) y cacheadas en memoria de aplicación.

### Clase: `User`
* **Definición:** Cuenta global persistente del jugador.
* **SPEC:** SPEC-AUTH-001, SPEC-AUTH-002, SPEC-AUTH-003, SPEC-AUTH-004
* **Atributos:**
    * `id: String` (Primary Key / UUID)
    * `username: String` (Unique, not null)
    * `passwordHash: String` (BCrypt-hashed, not null)
    * `email: String` (Unique)
    * `imgUrl: String`
    * `active: boolean`
    * `creationDate: Date`
    * `role: UserRole` (ADMIN | MODERATOR | PLAYER, default: PLAYER)
    * `failedLoginAttempts: int` (Contador de intentos fallidos, default: 0)
    * `lockedUntil: LocalDateTime` (Timestamp de desbloqueo tras lockout por 5 intentos fallidos)
    * `recoveryCode: String` (Código de 6 dígitos para recuperación de contraseña)
    * `recoveryCodeExpiration: LocalDateTime` (Expiración del recoveryCode)
* **Relaciones:**
    * `[User] o--(Agregación: 1 a N)--> [Deck]` mediante colección de objetos `DeckEntity`.
    * `[User] --(ID Relación: 1 a N)--> [RefreshToken]` mediante campo `userId`.

### Clase: `Deck`
* **Definición:** Configuración estática de mazo construida por el usuario.
* **Atributos:**
    * `id: String` (Primary Key / UUID)
    * `name: String`
    * `userId: String` (Identificador del dueño)
    * `staticCardIds: List<String>` (Colección indexada de exactamente 60 elementos)
* **Relaciones:**
    * `[Deck] --(ID Relación: 1 a 1)--> [User]` mediante campo `userId`.
    * `[Deck] --(ID Relación: 1 a 60)--> [Card]` mediante colección de identificadores primitivos `staticCardIds`.

### Clase: `Card` (Abstracta)
* **Definición:** Plantilla inmutable del catálogo maestro de cartas consumido desde la API externa `pokemontcg.io` y administrado en Caffeine Cache.
* **Atributos:**
    * `id: String` (Primary Key / Código único de carta de la API, Ej: 'base1-4')
    * `name: String`
    * `supertype: String` (Discriminador restrictivo: 'POKEMON', 'TRAINER', 'ENERGY')
    * `rarity: String`

### Clase: `PokemonCard`
* **Relaciones de Herencia:** `[PokemonCard] --(Herencia)--> [Card]`
* **Atributos:**
    * `hp: int` (Puntos de salud base de la carta)
    * `types: List<String>` (Tipos elementales de la carta, Ej: ['FIRE'], ['WATER', 'FIGHTING'])
    * `stage: String` (Estado evolutivo, Ej: 'BASIC', 'STAGE_1', 'STAGE_2')
    * `attacks: List<Attack>` (Lista inmutable de ataques de la carta)
    * `retreatCost: List<String>` (Coste de retirada como lista de tipos de energía, Ej: ['COLORLESS'])
    * `convertedRetreatCost: int` (Coste de retirada normalizado a enteros)
* **Relaciones:**
    * `[PokemonCard] *--(Composición: 1 a N)--> [Attack]`

### Clase: `Attack`
* **Definición:** Propiedad estructural interna exclusiva de una carta de Pokémon.
* **Atributos:**
    * `name: String`
    * `baseDamage: int`
    * `text: String` (Descripción textual del efecto secundario)
    * `energyCost: Map<String, Integer>` (Par Clave-Valor que define: Tipo de energía -> Cantidad mandatoria, Ej: `{"FIRE": 2, "COLORLESS": 1}`)

### Clase: `TrainerCard`
* **Relaciones de Herencia:** `[TrainerCard] --(Herencia)--> [Card]`
* **Atributos:**
    * `effectType: String` (Clasificación de uso, Valores: 'ITEM', 'SUPPORTER', 'STADIUM')
    * `text: String` (Especificación textual del efecto)

### Clase: `EnergyCard`
* **Relaciones de Herencia:** `[EnergyCard] --(Herencia)--> [Card]`
* **Atributos:**
    * `energyType: String` (Tipo de energía provisto, Valores: 'WATER', 'FIRE', 'LIGHTNING', 'COLORLESS', etc.)

### Clase: `RefreshToken`
* **SPEC:** SPEC-AUTH-006
* **Definición:** Token de refresco para rotación de JWT con expiración de 30 días.
* **Atributos:**
    * `id: String` (Primary Key / UUID)
    * `userId: String` (ID del usuario asociado)
    * `token: String` (Valor único del token de refresco)
    * `expiryDate: LocalDateTime` (Fecha de expiración)
    * `revoked: boolean` (Indica si el token fue revocado)
* **Relaciones:**
    * `[RefreshToken] --(ID Relación: N a 1)--> [User]` mediante campo `userId`.

---

## 3. MODELO DE ESTADO DE PARTIDA (EN MEMORIA / COLUMNA JSONB)

Representa el estado dinámico y mutante de una sesión de juego viva. Reside de forma primaria en los hilos virtuales de la JVM del servidor y se guarda de forma diferida en la tabla transaccional de PostgreSQL en formato JSONB.

### Clase: `GameState`
* **Definición:** Contenedor raíz semántico de una partida de cartas activa.
* **Atributos:**
    * `gameId: String` (Primary Key / UUID)
    * `phase: GamePhase` (Fase general del ciclo de vida del juego)
    * `turnPhase: TurnPhase` (Micro-fase interna del turno activo)
    * `turnPlayerId: String` (Identificador del jugador que posee la prioridad de acción)
    * `turnExpiresAt: Instant` (Timestamp absoluto del servidor que dicta cuándo expira el temporizador de la fase actual)
* **Relaciones:**
    * `[GameState] *--(Composición: 1 a 2)--> [PlayerState]` mapeado bidireccionalmente dentro de un objeto `Map<String, PlayerState>`.

### Clase: `PlayerState`
* **Definición:** Representación completa del tablero, zonas de juego e inventario oculto de un jugador específico dentro de la partida.
* **Atributos:**
    * `playerId: String` (UUID de sesión de juego asignado a la partida web)
    * `userId: String` (Vínculo al perfil persistente del usuario real)
    * `deckCardIds: List<String>` (Pila secuencial ordenada que representa el mazo restante boca abajo)
    * `prizeCardIds: List<String>` (Pila inmutable de cartas de premio tapadas del jugador)
    * `discardPile: List<String>` (Lista abierta e histórica de cartas enviadas a la pila de descarte)
* **Relaciones:**
    * `[PlayerState] --(ID Relación: 1 a 1)--> [User]` mediante campo `userId`.
    * `[PlayerState] *--(Composición: 1 a N)--> [ActiveCard]` subdividido explícitamente en tres estructuras espaciales de juego:
        * `hand`: Lista mutable de cartas activas alojadas en la mano del jugador.
        * `bench`: Lista mutable de instancias de cartas alojadas en la banca del tablero (Límite físico estricto de máximo 5 elementos).
        * `activePokemon`: Instancia única (0 o 1) que representa el Pokémon combatiente en el frente del tablero.

### Clase: `ActiveCard`
* **Definición:** Envoltura mutable de una instancia física de carta colocada en juego. Realiza el seguimiento de contadores dinámicos que alteran la partida en tiempo real.
* **Atributos:**
    * `instanceId: String` (UUID irrepetible generado al momento de mover una carta de la pila de mazo a la mano)
    * `staticCardId: String` (ID maestro que vincula la instancia con las propiedades estructurales inmutables de la carta)
    * `damageCounters: int` (Cantidad acumulada de daño. Salud real actual = `PokemonCard.hp - (damageCounters * 10)`)
    * `attachedEnergyCount: int` (Contador neto de cartas de energía unidas a esta instancia para pagar costes de ataque)
    * `statusConditions: List<CardState>` (Colección de enums de estados alterados activos sobre la carta)
* **Relaciones:**
    * `[ActiveCard] --(ID Relación: 1 a 1)--> [Card]` mediante campo `staticCardId` para resolver e interpolar los metadatos estáticos almacenados en la caché Caffeine.

---

## 4. INVARIANTES SEMÁNTICOS (ENUMERACIONES Y CONSTANTES)

### Enum: `GamePhase`
* **Uso:** Define el macroestado global del ciclo de la partida.
* **Valores:**
    * `AWAITING_PLAYERS`: El lobby espera la conexión del segundo jugador web.
    * `SETUP`: Inicialización automatizada (Barajado de mazo, robo de 7 cartas iniciales, verificación de regla Mulligan por ausencia de Pokémon básico, colocación de 6 cartas de premio).
    * `ACTIVE_PLAY`: Ciclo transaccional core donde los turnos de los jugadores se alternan.
    * `FINISHED`: Partida concluida por resolución de victoria.

### Enum: `TurnPhase`
* **Uso:** Controla la máquina de estados secuencial interna de cada turno individual dentro de `GamePhase.ACTIVE_PLAY`.
* **Valores:**
    * `DRAW_CARD`: Fase de inicio obligatoria donde el hilo virtual inyecta una carta del mazo a la mano del jugador activo. Si el mazo está vacío, cortocircuita el juego declarando la derrota inmediata del jugador.
    * `MAIN_ACTION`: Ventana interactiva libre donde el jugador puede realizar n-acciones (colocar energías, bajar básicos a la banca, evolucionar, usar cartas Trainer).
    * `ATTACK_EXECUTION`: Declaración formal de ofensiva. Dispara el pipeline de combate y avanza la partida de forma automática.
    * `BETWEEN_TURNS`: Micro-fase síncrona donde el backend procesa contadores de estados alterados (veneno, quemadura) e incrementa contadores temporales antes de ceder la prioridad al rival.

### Enum: `CardState`
* **Uso:** Condiciones de estado alterado persistentes en una instancia de `ActiveCard` de tipo Pokémon.
* **Valores:** `[ASLEEP, BURNED, CONFUSED, PARALYZED, POISONED]`

### Enum: `CardZone`
* **Uso:** Zona espacial del tablero donde reside una instancia de `ActiveCard`.
* **Valores:** `[HAND, BENCH, ACTIVE]`

### Enum: `UserRole`
* **Uso:** Roles para control de acceso basado en roles (RBAC).
* **Valores:**
    * `ADMIN`: Administrador del sistema con acceso total.
    * `MODERATOR`: Moderador con permisos de gestión de usuarios.
    * `PLAYER`: Jugador estándar (rol por defecto).

---

## 5. SUBSISTEMA DE AUTENTICACIÓN Y SEGURIDAD

### SPEC-AUTH-001: Registro de Usuario
* **Endpoint:** `POST /api/auth/register`
* **DTO Request:** `RegisterRequestDTO` (email, username, password, imgUrl)
* **Validaciones:**
    * Email único (valida contra `userRepository.findByEmail()`)
    * Username único (valida contra `userRepository.findByUsername()`)
    * Complejidad de contraseña validada por `PasswordValidator`:
        * Mínimo 8 caracteres
        * Al menos 1 mayúscula
        * Al menos 1 minúscula
        * Al menos 1 dígito
        * Al menos 1 caracter especial
* **Flujo:** Valida → Hashea con BCrypt → Crea `UserEntity` con rol `PLAYER` por defecto → Genera JWT + RefreshToken → Retorna `{token, refreshToken, user}`

### SPEC-AUTH-002: Inicio de Sesión
* **Endpoint:** `POST /api/auth/login`
* **DTO Request:** `LoginRequestDTO` (username, password)
* **Flujo:**
    1. Busca usuario por username
    2. Verifica si la cuenta está bloqueada (`lockedUntil > now`) → Rechaza con 401 si está bloqueada
    3. Verifica contraseña con `BCryptPasswordEncoder.matches()`
    4. Si falla: Incrementa `failedLoginAttempts`. Si llega a 5, setea `lockedUntil = now + 15 minutos` y devuelve mensaje de cuenta bloqueada
    5. Si éxito: Resetea `failedLoginAttempts = 0`, `lockedUntil = null`, genera JWT + RefreshToken
* **Salida:** `Map{token, refreshToken, user: UserDTO}`

### SPEC-AUTH-003: JWT Token Validation
* **Implementación:** `JwtTokenProvider`
* **Claims en JWT:** `sub` (userId), `username`, `role` (UserRole), `iat`, `exp`
* **Expiración:** Configurable via `jwt.expiration` (default: 24 horas)
* **Validaciones:** Firma HMAC-SHA256, expiración, claims requeridos
* **Resultado de validación:** `ValidationResult` enum con valores: `VALID`, `EXPIRED`, `INVALID_SIGNATURE`, `MALFORMED`, `UNSUPPORTED`

### SPEC-AUTH-004: Role-Based Access Control (RBAC)
* **Anotaciones:** `@PreAuthorize` en métodos de `UserController`
* **Permisos:**
    * `GET /api/users/**` → `hasRole('ADMIN')` (solo ADMIN puede listar usuarios)
    * `GET /api/users/{id}` → `hasRole('ADMIN') or #id == authentication.name` (ADMIN o el propio usuario)
    * Eliminación/actualización de otros usuarios → `hasRole('ADMIN')`
* **Configuración:** `@EnableMethodSecurity` en `SecurityConfig`
* **Rutas públicas:** `/api/auth/**`

### SPEC-AUTH-005: Password Complexity
* **Implementación:** `PasswordValidator` (Spring `@Component`)
* **Reglas:**
    * Longitud ≥ 8 caracteres
    * Al menos 1 letra mayúscula (A-Z)
    * Al menos 1 letra minúscula (a-z)
    * Al menos 1 dígito (0-9)
    * Al menos 1 caracter especial (!@#$%^&*()_+-=[]{};':"\\|,.<>/?`~)
* **Métodos:** `validate(password)` → `String` (null si es válido), `isValid(password)` → `boolean`

### SPEC-AUTH-006: Refresh Token Rotation
* **Implementación:** `RefreshTokenService`, `RefreshTokenEntity`, `RefreshTokenRepository`
* **Endpoints:**
    * `POST /api/auth/refresh` → Recibe `RefreshTokenRequestDTO{refreshToken}`, valida y emite nuevo par JWT + RefreshToken
    * `POST /api/auth/logout` → Revoca el refresh token activo
* **Flujo de rotación:**
    1. Busca el `RefreshTokenEntity` entrante
    2. Valida que no esté revocado y no haya expirado
    3. Revoca el token actual
    4. Genera nuevo par (JWT + RefreshToken con 30 días de expiración)
    5. Persiste el nuevo refresh token
* **Expiración:** 30 días configurable via `jwt.refresh-expiration-days`

### SPEC-AUTH-007: Account Lockout
* **Mecanismo:** Bloqueo automático tras 5 intentos fallidos de inicio de sesión
* **Duración:** 15 minutos (configurable en `AuthService.LOCKOUT_DURATION_MINUTES`)
* **Reset:** Al iniciar sesión exitosamente, `failedLoginAttempts` se resetea a 0
* **Verificación:** En cada intento de login, se chequea `lockedUntil > LocalDateTime.now()`

---

## 6. DIAGRAMA DE CLASES CONSOLIDADO (MERMAID.JS)

```mermaid
classDiagram
    %% --- UNIVERSO ESTÁTICO / PERSISTENTE ---
    class User {
        -String id
        -String username
        -String passwordHash
        -String email
        -String imgUrl
        -boolean active
        -Date creationDate
        -UserRole role
        -int failedLoginAttempts
        -LocalDateTime lockedUntil
        -String recoveryCode
        -LocalDateTime recoveryCodeExpiration
    }

    class Deck {
        -String id
        -String name
        -String userId
        -List~String~ staticCardIds
        +validateDeck() boolean
    }

    class Card {
        <<abstract>>
        -String id
        -String name
        -String supertype
        -String rarity
    }

    class PokemonCard {
        -int hp
        -List~String~ types
        -String stage
        -List~Attack~ attacks
        -List~String~ retreatCost
        -int convertedRetreatCost
    }

    class Attack {
        -String name
        -int baseDamage
        -String text
        -Map~String, Integer~ energyCost
    }

    class TrainerCard {
        -String effectType
        -String text
    }

    class EnergyCard {
        -String energyType
    }

    class RefreshToken {
        -String id
        -String userId
        -String token
        -LocalDateTime expiryDate
        -boolean revoked
        +create(String userId, String token, int expirationDays) RefreshTokenEntity
    }

    %% --- UNIVERSO DINÁMICO / DE PARTIDA ---
    class GameState {
        -String gameId
        -GamePhase phase
        -TurnPhase turnPhase
        -String turnPlayerId
        -Instant turnExpiresAt
        -Map~String, PlayerState~ players
        +getPlayerById(String id) PlayerState
        +getOpponentOf(String id) PlayerState
    }

    class PlayerState {
        -String playerId
        -String userId
        -List~ActiveCard~ hand
        -List~String~ deckCardIds
        -ActiveCard activePokemon
        -List~ActiveCard~ bench
        -List~String~ prizeCardIds
        -List~String~ discardPile
        +hasState(CardState state) boolean
    }

    class ActiveCard {
        -String instanceId
        -String staticCardId
        -int damageCounters
        -int attachedEnergyCount
        -List~CardState~ statusConditions
        -CardZone zone
        +applyDamage(int amount) void
        +heal(int amount) void
    }

    %% --- ENUMS ---
    class GamePhase { <<enumeration>> AWAITING_PLAYERS \n SETUP \n ACTIVE_PLAY \n FINISHED }
    class TurnPhase { <<enumeration>> DRAW_CARD \n MAIN_ACTION \n ATTACK_EXECUTION \n BETWEEN_TURNS }
    class CardState { <<enumeration>> ASLEEP \n BURNED \n CONFUSED \n PARALYZED \n POISONED }
    class CardZone { <<enumeration>> HAND \n BENCH \n ACTIVE }
    class UserRole { <<enumeration>> ADMIN \n MODERATOR \n PLAYER }

    %% --- RELACIONES ---
    User "1" --> "*" Deck : Posee
    User "1" --> "*" RefreshToken : Posee
    Deck "1" --> "60" Card : Contiene (por ID)
    Card <|-- PokemonCard
    Card <|-- TrainerCard
    Card <|-- EnergyCard
    PokemonCard "1" *-- "*" Attack : Conoce
    User *-- UserRole

    GameState "1" *-- "2" PlayerState : Alberga
    GameState *-- GamePhase
    GameState *-- TurnPhase
    PlayerState "1" *-- "*" ActiveCard : Gestiona en zonas
    ActiveCard "1" --> "1" Card : Referencia metadatos (por ID)
    ActiveCard *-- CardState
    ActiveCard *-- CardZone : Zona espacial
    PlayerState "1" --> "1" User : Vinculado a (por ID)

---

## 7. SUBSISTEMA DE COMUNICACIÓN EN TIEMPO REAL (WEBSOCKET)

### SPEC-REALTIME-001: WebSocket Session Management
* **Implementación:** `GameSessionManager` (`websockets/session/GameSessionManager.java`)
* **Responsabilidad:** Rastrea sesiones WebSocket activas por partida y por jugador.
* **Estructura:** Tres mapas `ConcurrentHashMap` thread-safe:
  * `gameSessions: Map<gameId, Set<sessionId>>` — sesiones activas por partida
  * `sessionToGame: Map<sessionId, gameId>` — resolución inversa
  * `sessionToPlayer: Map<sessionId, playerId>` — identidad del jugador
* **Métodos:** `register()`, `unregister()`, `getPlayerSessions()`, `getPlayerId()`, `getGameId()`, `isGameActive()`, `getActivePlayers()`
* **Configuración STOMP:** Endpoint `/game-ws` con SockJS fallback; broker con prefijos `/topic`, `/queue`; destino de aplicación `/app`; destino de usuario `/user`.

### SPEC-REALTIME-002: Game State Broadcasting
* **Implementación:** `GameBroadcastManager` (`websockets/broadcast/GameBroadcastManager.java`)
* **Responsabilidad:** Centraliza el envío de actualizaciones de estado a los jugadores vía WebSocket.
* **Mecanismo:**
  1. `registerSession()` — Delega en `GameSessionManager.register()`
  2. `broadcastWithFog()` — Itera sobre todos los jugadores de una partida, aplica `FogOfWarFilter.filterForPlayer()` para obtener una vista filtrada específica para cada jugador, y envía el estado al destino `/queue/game-state` de cada uno.
  3. `broadcastGameOver()` — Envía evento `GAME_OVER` al tópico público `/topic/game/{gameId}` con el resultado (`MatchResultDTO`) y la razón (victoria por turnos, rendición, etc.).
* **Envelope:** `GameEventMessage` — Contenedor con campos `type`, `payload`, `timestamp`. Tipos: `GAME_STATE_UPDATE`, `COMBAT_LOG`, `GAME_OVER`, `TURN_START`, `ERROR`, `INFO`.

### SPEC-REALTIME-003: Turn Timeout Monitor
* **Implementación:** `TurnTimeoutTask` (`websockets/timeout/TurnTimeoutTask.java`)
* **Responsabilidad:** Monitorea partidas activas cada 10 segundos. Cuando `turnExpiresAt` es alcanzado, auto-avanza `MAIN_ACTION → ATTACK_EXECUTION`.
* **Mecanismo:**
  * `@PostConstruct start()`: Programa un `ScheduledExecutorService` con intervalo fijo de 10s.
  * `checkTimeouts()`: Consulta todas las partidas con `GamePhase.ACTIVE_PLAY` mediante `gameRepository.findByPhase()`.
  * `handleTimeout()`: Si `TurnPhase == MAIN_ACTION`, avanza a `ATTACK_EXECUTION`, persiste y notifica al jugador via `/queue/game-state`.
  * `notifyPlayer()`: Envía un `GameEventMessage` de tipo `INFO` al jugador cuyo turno expiró.

### SPEC-REALTIME-004: Fog of War (Niebla de Guerra)
* **Implementación:** `FogOfWarFilter` (`websockets/filter/FogOfWarFilter.java`)
* **Responsabilidad:** Oculta zonas privadas del oponente antes de enviar el estado a cada jugador. Ver `GAME_SPEC.md §Flujo B`.
* **Reglas de enmascaramiento (para el jugador NO objetivo):**
  * `deckCardIds` → `null`
  * `prizeCardIds` → `null`
  * `hand` → Cada carta se reduce a solo su `instanceId` (todos los demás campos `null`/`0`)
  * `activePokemon` y `bench` → **Visibles** (información pública)

### SPEC-REALTIME-005: WebSocket JWT Authentication
* **Implementación:** `WebSocketConfig` (`configs/WebSocketConfig.java`)
* **Mecanismo:** Interceptor `ChannelInterceptor` en el canal entrante que intercepta `StompCommand.CONNECT`, extrae el header `Authorization: Bearer <token>`, valida el JWT via `JwtTokenProvider.validateTokenSimple()`, extrae el userId y lo establece como `Principal` en la sesión WebSocket.
* **Endpoints STOMP del controlador** (`GameWebSocketController`):

| Destino | Método | Descripción |
|---------|--------|-------------|
| `/game.join` | `joinGame()` | Registra sesión y difunde estado actual |
| `/game.start` | `startGame()` | Transiciona SETUP → ACTIVE_PLAY |
| `/game.draw` | `drawCard()` | Ejecuta robo de carta |
| `/game.play` | `playCard()` | Juega carta (PLAY_BASIC, ATTACH_ENERGY, EVOLVE, TRAINER) |
| `/game.attack` | `attack()` | Ejecuta ataque del Pokémon activo |
| `/game.retreat` | `retreat()` | Retira Pokémon activo a la banca |
| `/game.endTurn` | `endTurn()` | Finaliza turno actual |
| `/game.concede` | `concede()` | Rinde la partida |

* **Dependencias del controlador (constructor injection):** `GameService`, `TurnService`, `AttackService`, `MainActionService`, `PokemonSwitchService`, `GameBroadcastManager`.

### SPEC-REALTIME-006: GameWebSocketPayload
* **Implementación:** `GameWebSocketPayload` (`websockets/payload/GameWebSocketPayload.java`)
* **Campos:** `gameId` (@NotBlank), `userId` (@NotBlank), `cardId`, `targetInstanceId`, `actionType`, `attackIndex`, `benchTargetInstanceId`

---

## 8. HERRAMIENTAS DE CALIDAD Y COBERTURA

### SPEC-QUALITY-001: Jacoco Code Coverage
* **Plugin:** `jacoco-maven-plugin 0.8.12` configurado en `pom.xml` con objetivos `prepare-agent` y `check`.
* **Umbrales actuales:** LINE ≥ 0.18, BRANCH ≥ 0.09 (umbrales iniciales; incrementar progresivamente hacia 0.80).
* **Exclusiones:** `**/configs/**`, `**/dtos/**`, `**/exceptions/**`, `**/domains/**`, `**/Application.class`.
* **Comando:** `mvn clean verify` ejecuta tests + JaCoCo check.

---

## 9. AUTH LAYER ANALYSIS SUMMARY (from consolidated auth docs)

### Current State vs. Spec Gap
The authentication layer has **solid foundations (JWT, BCrypt)** but **critical implementation gaps** exist between current code and the SPEC-AUTH-001 through SPEC-AUTH-007 definitions in this document.

### Critical Issues (Must Fix)
| Issue | Current | Spec | File |
|-------|---------|------|------|
| UserMapper.toEntity() | Empty method | Map RegisterRequestDTO → UserEntity | `UserMapper.java:53` |
| AuthException handler | Missing | Return 401 Unauthorized | `GameExceptionHandler.java` |
| /api/auth/** access | Requires HTTP Basic | Public (permitAll) | `SecurityConfig.java:34` |
| UUID/String consistency | Mixed | String everywhere | `UserEntity`, `User`, `AuthService` |
| RBAC | None | UserRole enum + @PreAuthorize | `UserController` |
| Refresh tokens | None | 30-day rotation | Missing classes |

### High-Priority Missing Features
- **PasswordValidator** component (SPEC-AUTH-005): complexity rules not enforced
- **Account lockout** (SPEC-AUTH-007): 5 failed attempts → 15min lockout
- **RefreshTokenEntity/Service/Repository** (SPEC-AUTH-006): rotation endpoints
- **JWT claims**: add `role` claim (currently only `sub`, `username`)
- **OAuth2 Resource Server**: disabled, should enable Bearer token support

### Security Debt
- Hard-coded credentials: `admin/123` in `application.properties`
- JWT secret hardcoded (Base64 string)
- No rate limiting, no email verification, no password reset flow

### Test Users (data.sql)
- `ash_ketchum` / `ash@pallet.town` — ID: `550e8400-e29b-41d4-a716-446655440001`
- `gary_oak` / `gary@pallet.town` — ID: `550e8400-e29b-41d4-a716-446655440002`
- Password hashes are placeholders

### Immediate Action Plan
1. Implement `UserMapper.toEntity()` with BCrypt hashing
2. Add `/api/auth/**` to `permitAll()` in `SecurityConfig`
3. Add `AuthenticationException` handler returning 401
4. Standardize all IDs to `String` (remove UUID type usage)
5. Implement `PasswordValidator` per SPEC-AUTH-005