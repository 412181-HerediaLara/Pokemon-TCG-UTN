# ESPECIFICACIÓN DE NEGOCIO: REGLAMENTO Y REQUISITOS (GAME_SPEC.md)

Este documento contiene las reglas de negocio, invariantes lógicos, estructuras de datos y flujos secuenciales funcionales para el clon de Pokémon TCG. Actúa como el contrato supremo del sistema (fuente de verdad) para humanos y agentes de IA.

---

## 1. INVARIANTES Y REGLAS DE NEGOCIO GLOBALES

### REGLA-01: Restricciones Estrictas de Mazo (Deck Constraints)
* **Tamaño Fijo:** Un mazo debe contener exactamente sesenta (60) cartas. No se permiten mazos de menor o mayor tamaño.
* **Límite de Copias:** Un mazo puede contener un máximo de cuatro (4) copias de cartas que compartan exactamente el mismo nombre estático (Ej: "Pikachu").
* **Excepción de Energía:** Las cartas de tipo `EnergyCard` marcadas como "Básicas" (Fire, Water, Grass, etc.) están exentas del límite de copias; un mazo puede contener hasta 59 energías básicas.
* **Condición de Viabilidad:** Un mazo debe poseer obligatoriamente al menos una (1) carta de tipo `PokemonCard` cuyo atributo `stage` sea igual a 'BASIC'.

### REGLA-02: Condición de Victoria (Victory Conditions)
La partida cambia instantáneamente a la fase `GamePhase.FINISHED` si ocurre cualquiera de los siguientes tres desencadenantes de negocio:
1. **Extracción de Premios (Prize Out):** Un jugador reduce el tamaño de su colección `prizeCardIds` a cero (0). El jugador actual es declarado **Ganador**.
2. **Tablero Vacío (Bench Out):** El Pokémon activo (`activePokemon`) de un jugador es derrotado (Knockout) y el jugador no posee ninguna carta en su banca (`bench`) para reemplazarlo. El jugador rival es declarado **Ganador**.
3. **Mazo Agotado (Deck Out / Decking):** Al inicio de su fase `TurnPhase.DRAW_CARD`, un jugador debe robar una carta, pero su pila `deckCardIds` contiene cero (0) elementos. El jugador que debía robar es declarado **Perdedor de forma inmediata**.

---

## 2. DICCIONARIO DE ENTIDADES DEL MODELO DE NEGOCIO

### Universo A: Entidades Estáticas (Catálogo Maestro)
Son inmutables y actúan como plantillas cargadas en memoria (Caffeine Cache).

* **`User`**: Cuenta de jugador persistente. Posee `id` (UUID), `username` (único), `passwordHash` (BCrypt), `email`, `imgUrl`, `active`, `creationDate`, `role` (`UserRole`: ADMIN/MODERATOR/PLAYER), `failedLoginAttempts` (contador de lockout), `lockedUntil` (timestamp de desbloqueo), `recoveryCode` y `recoveryCodeExpiration`. Implementa SPEC-AUTH-001 a SPEC-AUTH-007 con registro, login, JWT, refresh token rotation, password complexity y account lockout.
* **`Deck`**: Agrupación funcional de cartas. Contiene `id`, `name`, `userId` y una lista indexada de 60 `staticCardIds`.
* **`Card` (Abstracta)**: Base del catálogo. Define `id` (código de API externa, Ej: 'xy1-1'), `name`, `supertype` ('POKEMON', 'TRAINER', 'ENERGY') y `rarity`.
    * **`PokemonCard`**: Extiende de `Card`. Define `hp` (vida base), `types` (`List<String>` con tipos elementales, Ej: ['FIRE'], ['WATER', 'FIGHTING']), `stage` ('BASIC', 'STAGE_1'), `attacks` (`List<Attack>` inmutable), `retreatCost` (`List<String>` tipos de energía para retirada, Ej: ['COLORLESS']), y `convertedRetreatCost` (`int` coste normalizado).
    * **`Attack`**: Pertenece a `PokemonCard`. Posee `name`, `baseDamage`, `text` descriptivo y un mapa de coste energético `energyCost` (`Map<String, Integer>`).
    * **`TrainerCard`**: Extiende de `Card`. Define `effectType` ('ITEM', 'SUPPORTER', 'STADIUM') y el `text` del efecto.
    * **`EnergyCard`**: Extiende de `Card`. Define el `energyType` elemental que provee.

### Universo B: Entidades Dinámicas (Tablero de Partida)
Representan el estado vivo de una sesión web activa.

* **`GameState`**: Raíz de la partida. Controla `gameId`, `phase` (GamePhase), `turnPhase` (TurnPhase), `turnPlayerId` (String) y `turnExpiresAt` (Instant absoluto de tiempo del servidor). Posee un mapa de dos jugadores: `Map<String, PlayerState> players`.
* **`PlayerState`**: Tablero individual de un jugador. Mantiene colecciones de strings de IDs de cartas para las zonas ciegas/abiertas: `deckCardIds` (Pila ordenada), `prizeCardIds` (6 premios tapados) y `discardPile` (Pila abierta de descarte). Mantiene colecciones de objetos `ActiveCard` para las zonas físicas visibles: `hand` (Mano), `bench` (Banca, máximo 5) y el campo unitario `activePokemon`.
* **`ActiveCard`**: Envoltura de una instancia física colocada en el tablero. Rastrea `instanceId` (UUID único de instancia), `staticCardId` (puntero al catálogo maestro), `damageCounters` (daño acumulado, cada contador equivale a 10 de daño), `attachedEnergyCount` (cantidad de energías acopladas a la carta), la lista de condiciones activas `statusConditions` (List de CardState) y `zone` (`CardZone`: HAND, BENCH, ACTIVE) indicando su zona espacial en el tablero.

---

## 3. CICLO DE VIDA DE LA PARTIDA: MÁQUINA DE ESTADOS FINITOS (FSM)
[AWAITING_PLAYERS] ---> [SETUP] ---> [ACTIVE_PLAY] ---> [FINISHED] 
| (Turn Loops)
+-> DRAW_CARD
+-> MAIN_ACTION
+-> ATTACK_EXECUTION
+-> BETWEEN_TURNS

### Fase I: `GamePhase.AWAITING_PLAYERS`
* **Condición de Entrada:** Servidor recibe la orden de creación de partida por el Jugador 1.
* **Regla de Negocio:** La partida permanece bloqueada en este estado. El servidor expone un identificador de lobby. Al conectarse un usuario con un `userId` diferente y un mazo válido ratificado por `validateDeck()`, la FSM asocia ambos perfiles y efectúa la transición automática a `GamePhase.SETUP`.

### Fase II: `GamePhase.SETUP` (Inicialización Automatizada)
El hilo virtual de la partida ejecuta de forma secuencial y sin intervención humana los siguientes pasos reglamentarios:
1. **Mezclado (Shuffle):** Se clona la lista de 60 cartas del mazo del usuario y se desordena utilizando un algoritmo pseudoaleatorio seguro.
2. **Robo Inicial:** Cada jugador extrae las primeras 7 cartas de su `deckCardIds` y las transfiere a su colección `hand`.
3. **Verificación de Mulligan (Invariante de Inicio):**
    * *Evaluación:* El sistema examina la mano de ambos jugadores buscando al menos un Pokémon cuyo subtipo sea `stage == 'BASIC'`.
    * *Acción Correctiva (Mulligan):* Si un jugador no posee Pokémon básicos en su mano inicial, está obligado a revelar su mano al rival, devolver las 7 cartas a su `deckCardIds`, re-barajar el mazo y volver a robar 7 cartas. Por cada Mulligan consecutivo del jugador afectado, el oponente obtiene el derecho opcional de robar una (1) carta extra de su propio mazo cuando finalice el Setup.
4. **Colocación de Cartas de Premio:** El sistema extrae las siguientes 6 cartas del tope del mazo de cada jugador y las almacena de forma aislada en la lista `prizeCardIds`. Estas cartas permanecen ocultas (boca abajo).
5. **Transición:** FSM sortea de forma equitativa el orden del primer turno, escribe el ID del ganador en `turnPlayerId`, calcula el tiempo absoluto límite `turnExpiresAt` y pasa el macroestado a `GamePhase.ACTIVE_PLAY` en la sub-fase `TurnPhase.DRAW_CARD`.

### Fase III: `GamePhase.ACTIVE_PLAY` (El Bucle de Turnos)
El juego itera cíclicamente a través de las siguientes sub-fases de turno:

#### Sub-fase 1: `TurnPhase.DRAW_CARD`
* **Acción:** El hilo de la partida extrae la carta del tope de `deckCardIds` del jugador activo y la inserta en su mano (`hand`).
* **Verificación:** Aplica control de `REGLA-02 (Deck Out)`. Si es exitoso, transiciona automáticamente a `TurnPhase.MAIN_ACTION`.

#### Sub-fase 2: `TurnPhase.MAIN_ACTION` (Fase Interactiva del Jugador)
El jugador activo puede enviar comandos concurrentes de forma libre hasta que decida finalizar su turno declarando un ataque o cediendo la prioridad. Acciones legales permitidas:
* **Bajar Pokémon Básico:** Mover una carta con `stage == 'BASIC'` desde la mano hacia un espacio vacío de la banca (`bench`), controlando el límite máximo estricto de 5 puestos.
* **Unir Energía (Límite por turno):** Mover una carta de tipo `EnergyCard` desde la mano hacia cualquier instancia `ActiveCard` en juego (ya sea en la banca o activo). **Invariante:** Solo se permite realizar esta acción una (1) vez por turno. El sistema bloquea micro-peticiones posteriores del mismo comando.
* **Evolucionar un Pokémon:** Colocar una carta Pokémon de la mano sobre una instancia en juego cuyo nombre base sea la pre-evolución legal de la carta entrante. **Restricción:** No se puede evolucionar un Pokémon en el mismo turno en que fue colocado en el tablero, ni durante el primer turno de la partida. Al evolucionar, se eliminan todas las condiciones alteradas en `statusConditions`, pero se conservan los `damageCounters` acumulados.
* **Retirar Pokémon Activo:** Pagar el coste estático de retirada (`retreatCost`) descartando la cantidad equivalente de cartas de energía unidas hacia la pila `discardPile`. Intercambia la posición de la carta activa con un Pokémon elegido de la banca. Se eliminan los estados alterados de la carta que pasa a la banca.
* **Jugar Carta Trainer (Strategy):** Activar el efecto de un objeto o partidario desde la mano. Ejecuta la lógica funcional desacoplada de la carta y la mueve a `discardPile`. **Invariante:** Las cartas de subtipo 'SUPPORTER' solo pueden jugarse una (1) vez por turno.
* **Transición:** Ocurre si el jugador declara formalmente un ataque legal (pasa a `TurnPhase.ATTACK_EXECUTION`) o si el temporizador del servidor llega al límite absoluto configurado en `turnExpiresAt`. El `TurnTimeoutTask` (SPEC-REALTIME-003) monitorea partidas activas cada 10 segundos y auto-avanza `MAIN_ACTION → ATTACK_EXECUTION` cuando expira el tiempo, notificando al jugador via WebSocket. Si expira durante `ATTACK_EXECUTION`, transiciona directamente a `TurnPhase.BETWEEN_TURNS`.

#### Sub-fase 3: `TurnPhase.ATTACK_EXECUTION`
* **Acción:** Se congela la entrada de comandos interactivos del cliente Angular. La FSM delega el control al pipeline secuencial de combate de forma mono-hilo. Una vez resuelto el cálculo de daños y knockouts, se efectúa la transición automática hacia `TurnPhase.BETWEEN_TURNS`.

#### Sub-fase 4: `TurnPhase.BETWEEN_TURNS` (Micro-fase de Mantenimiento)
El motor evalúa el tablero de forma neutral aplicando las siguientes mecánicas:
1. **Resolución de Condiciones:**
    * Si un Pokémon posee la condición `POISONED`, el sistema le añade de forma directa 1 contador de daño (`damageCounters += 1`).
    * Si posee la condición `BURNED`, añade 2 contadores de daño, luego ejecuta un lanzamiento de moneda virtual; si sale cara, el Pokémon se cura de la quemadura y remueve el estado de su lista.
    * Si posee la condición `ASLEEP`, se ejecuta un lanzamiento de moneda; si sale cara, el Pokémon se despierta, de lo contrario permanece dormido.
    * Si posee la condición `PARALYZED`, el sistema remueve el estado de la lista al finalizar esta fase, permitiendo que el jugador afectado pueda volver a atacar o retirarse en el siguiente turno (la parálisis dura exactamente un turno completo del jugador afectado).
2. **Evaluación de Knockouts:** Aplica el flujo de derrota de cartas y actualización de premios.
3. **Alternancia de Turno:** Si no se cumplen las condiciones de victoria de la `REGLA-02`, el sistema intercambia el `turnPlayerId` por el ID del rival, cambia la sub-fase a `TurnPhase.DRAW_CARD`, resetea el reloj absoluto `turnExpiresAt` con la duración configurada y notifica a ambos clientes.

---

## 4. FLUJOS SECUENCIALES DE NEGOCIO DETALLADOS

### Flujo A: El Pipeline de Combate (Chain of Responsibility)
Cuando un jugador declara un ataque en `TurnPhase.ATTACK_EXECUTION`, la lógica de negocio se procesa de forma estricta siguiendo estos pasos secuenciales:
[Verificar Energías] -> [Chequear Estados] -> [Calcular Debilidad] -> [Aplicar Daño] -> [Validar KO y Premios]

1. **Paso 1 (Validación de Coste):** El sistema extrae el mapa `energyCost` del ataque seleccionado en la plantilla estática. Compara los requisitos elementales contra la cantidad de energías unidas (`attachedEnergyCount`) a la instancia `ActiveCard` atacante. Si los requisitos no se cumplen, el flujo se cancela con un error de validación y el turno expira de forma directa sin infligir daño.
2. **Paso 2 (Chequeo de Estado Alterado):** Inspecciona la lista `statusConditions` del Pokémon activo atacante:
    * *Dormido (`ASLEEP`) o Paralizado (`PARALYZED`):* El ataque se aborta inmediatamente. El pipeline se corta y se pasa a la siguiente fase de mantenimiento.
    * *Confundido (`CONFUSED`):* El sistema genera una marca determinista de reloj para simular el lanzamiento de una moneda:
        * *Si sale Cara (Éxito):* El ataque procede normalmente hacia el siguiente paso de la cadena.
        * *Si sale Cruz (Fallo):* El ataque se cancela por completo, no inflige daño al rival y el atacante recibe de forma automática 3 contadores de daño sobre sí mismo (`damageCounters += 3`). Se ejecuta un cortocircuito (*short-circuit*) del pipeline.
3. **Paso 3 (Cálculo de Modificadores de Tipo):** El sistema lee el tipo elemental estático (`pokemonType`) de la carta atacante y lo contrasta contra los atributos de debilidad y resistencia de la plantilla de la carta defensora rival:
    * *Debilidad:* Si el defensor es débil al tipo del atacante, el daño base del ataque se multiplica exactamente por dos (`dañoFinal = dañoBase * 2`).
    * *Resistencia:* Si el defensor posee resistencia al tipo del atacante, se le resta el valor estático estipulado en la carta (generalmente se reduce el daño final en 20 o 30 puntos).
4. **Paso 4 (Aplicación Física de Daño):** Muta la instancia defensora en memoria sumando los contadores calculados al atributo `damageCounters` del Pokémon rival: `damageCounters += (dañoFinal / 10)`.
5. **Paso 5 (Resolución de Derrota / Knockout):** El sistema evalúa de forma atómica si el daño acumulado es igual o mayor a los puntos de vida base de la carta (`ActiveCard.damageCounters * 10 >= PokemonCard.hp`):
    * *Acción si se cumple:* El Pokémon defensor es declarado fuera de combate. Todas sus cartas de energía unidas y la carta base se remueven del tablero y se inyectan en la lista `discardPile` del dueño.
    * *Asignación de Premio:* El jugador atacante extrae el ID del tope de su lista oculta `prizeCardIds` y lo transfiere a su mano visible `hand`.
    * *Chequeo de Victoria:* Se evalúan inmediatamente las condiciones de la `REGLA-02`.

### Flujo B: La Niebla de Guerra (Fog of War)
Para garantizar la integridad competitiva del juego en tiempo real a través de WebSockets, la lógica de negocio exige obstruir los datos confidenciales del servidor antes de despacharlos por red. La implementación está en `FogOfWarFilter` (SPEC-REALTIME-004), utilizada por `GameBroadcastManager` (SPEC-REALTIME-002):

1. **Petición de Actualización:** El bucle de juego genera un cambio en el `GameState`. El sistema intercepta el envío y divide el despacho en dos tareas separadas (una para cada conexión WebSocket activa).
2. **Construcción del Snapshot para el Jugador 1 (`targetPlayerId == Player1`):**
    * *Zonas Propias:* Mapea sus listas `hand`, `bench` y `activePokemon` leyendo los metadatos de Caffeine Cache para rellenar nombres, imágenes y ataques de cartas reales.
    * *Zonas Oponentes:* Modifica dinámicamente las referencias del Jugador 2. Las colecciones visibles del tablero (`bench` y `activePokemon` del rival) exponen sus datos reales. Sin embargo, las colecciones privadas (`hand`, `deckCardIds`, `prizeCardIds` del rival) **sufren una mutación estructural forzada, seteando todos los campos semánticos de información a valores físicos `null`**. Solo conserva el `instanceId`.
3. **Despacho Asimétrico:** El servidor web emite por canales cifrados separados e indepenientes los dos JSON resultantes, imposibilitando físicamente que un usuario malintencionado pueda leer las cartas del contrincante examinando las herramientas de desarrollo del navegador web.

---

## 5. PROTOCOLO DE COMUNICACIÓN EN TIEMPO REAL (WEBSOCKET / STOMP)

La comunicación entre el frontend Angular y el backend Spring Boot se realiza mediante WebSockets con el protocolo STOMP.

### Conexión

* **Endpoint WebSocket:** `ws://host/game-ws` con SockJS fallback
* **Autenticación:** En el frame `STOMP CONNECT`, se envía un header `Authorization: Bearer <JWT>`. El interceptor en `WebSocketConfig` (SPEC-REALTIME-005) valida el token y establece el `Principal`.
* **Broker:** `/topic` (público), `/queue` (privado por usuario)
* **Destino de aplicación:** `/app` (prefijo para mensajes del cliente → servidor)
* **Destino de usuario:** `/user` (prefijo para mensajes del servidor → cliente específico)

### Formato de Mensajes

Todos los mensajes del servidor usan el envelope `GameEventMessage` (SPEC-REALTIME-002):
```json
{
  "type": "GAME_STATE_UPDATE",
  "payload": { ... },
  "timestamp": "2025-01-01T12:00:00Z"
}
```

**Tipos de evento:**
| Tipo | Significado |
|------|-------------|
| `GAME_STATE_UPDATE` | Estado filtrado de la partida (por jugador) |
| `COMBAT_LOG` | Log de ataque/daño/knockout |
| `GAME_OVER` | Partida finalizada (resultado + razón) |
| `TURN_START` | Nuevo turno iniciado |
| `ERROR` | Error de validación o excepción |
| `INFO` | Mensaje informativo (timeout, join, etc.) |

### Mapa de Destinos STOMP

| Cliente → Servidor (`/app/...`) | Descripción |
|---------------------------------|-------------|
| `/game.join` | Unirse a una partida |
| `/game.start` | Iniciar partida (transición SETUP → ACTIVE_PLAY) |
| `/game.draw` | Robar carta |
| `/game.play` | Jugar carta (PLAY_BASIC, ATTACH_ENERGY, EVOLVE, TRAINER) |
| `/game.attack` | Declarar ataque |
| `/game.retreat` | Retirar Pokémon activo |
| `/game.endTurn` | Finalizar turno |
| `/game.concede` | Rendirse |

| Servidor → Cliente | Descripción |
|-------------------|-------------|
| `/user/{userId}/queue/game-state` | Estado filtrado por jugador (fog-of-war) |
| `/topic/game/{gameId}` | Eventos de fin de partida |

### Flujo de Mensajes Típico

```
1. Cliente se conecta: CONNECT /game-ws (Authorization: Bearer <JWT>)
2. Servidor valida JWT → establece Principal
3. Cliente envía: SEND /app/game.join {gameId, userId}
4. Servidor responde: MESSAGE /user/{userId}/queue/game-state {state filtrado}
5. Cliente envía: SEND /app/game.start {gameId, userId}
6. Servidor responde: MESSAGE /user/{userId}/queue/game-state {state con phase=ACTIVE_PLAY}
7. (Loop de turnos...)
8. Fin de partida: MESSAGE /topic/game/{gameId} {GAME_OVER, resultado}
```

### Manejo de Reconexión

* SockJS habilita transporte de respaldo (XHR streaming, XHR polling) si WebSocket nativo no está disponible
* `GameSessionManager` mantiene un mapeo sesión↔jugador↔partida para permitir reconexión
* En caso de desconexión, el servidor continúa la partida; al reconectar, el cliente obtiene el estado actual via `/game.join`