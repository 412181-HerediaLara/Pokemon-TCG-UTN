# DOCUMENTO DE ESPECIFICACIONES: GAME ENGINE — Pokemon TCG Clone

## Índice

1. [GameConstants](#1-gameconstants)
2. [VictoryConditionService](#2-victoryconditionservice)
3. [MoveValidator](#3-movevalidator)
4. [GameSetupService](#4-gamesetupservice)
5. [TurnService](#5-turnservice)
6. [MainActionService](#6-mainactionservice)
7. [PokemonSwitchService](#7-pokemonswitchservice)
8. [DamageCalculationService](#8-damagecalculationservice)
9. [StatusEffectService](#9-statuseffectservice)
10. [AttackService](#10-attackservice)
11. [GameService (modificación)](#11-gameservice)
12. [GameController (modificación)](#12-gamecontroller)

---

## 1. `GameConstants`

**Paquete:** `utils.constants`
**Archivo:** `GameConstants.java` (modificar stub existente)
**Responsabilidad:** Centralizar todas las constantes mágicas del juego en un solo lugar.

### Propósito
Evitar números mágicos dispersos en el código. Cada valor del juego que pueda cambiar o que tenga significado semántico se define aquí como `public static final`.

### Constantes a definir

```java
// Mazo
DECK_SIZE = 60
INITIAL_HAND_SIZE = 7
PRIZE_CARDS_COUNT = 6
MAX_COPIES_PER_CARD = 4

// Tablero
MAX_BENCH_SIZE = 5
MAX_ENERGY_PER_TURN = 1
MAX_SUPPORTER_PER_TURN = 1

// Tiempo
TURN_TIMEOUT_SECONDS = 120

// Daño
DAMAGE_PER_COUNTER = 10

// Mulligan
MULLIGAN_EXTRA_CARDS = 1

// Pokemon
BASIC_STAGE = "BASIC"
```

### Buenas practicas
- Constructor privado para evitar instanciacion
- Solo constantes, no logica
- Comments en cada constante explicando su origen (ej: "REGLA-01: mazo = 60 cartas")

### Patrones de diseno
| patron | Aplicable | Nota |
|--------|-----------|------|
| **Constant Object** | Si | La clase en si es un objeto constante. No es un patron GoF clasico pero es la practica estandar en Java |
| Singleton | No | No se necesita, es una clase de constants estaticas |

---

## 2. `VictoryConditionService`

**Paquete:** `services.game`
**Archivo:** `VictoryConditionService.java` (nuevo)
**Responsabilidad:** Evaluar si se cumplen las condiciones de victoria despues de CADA accion que altere el tablero.

### Propósito
Centralizar la logica de las 3 condiciones de victoria (REGLA-02) en un solo componente testable. Se ejecuta despues de cada ataque, knockout, y al inicio del turno (deck out).

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `checkAfterAction` | `GameStateEntity game, String actionPlayerId` | `Optional<VictoryType>` | Chequea las 3 condiciones. Retorna el tipo de victoria si alguno se cumple, vacio si no. |
| `checkPrizeOut` | `PlayerStateEntity player` | `boolean` | `prizeCardIds.isEmpty()` -> el jugador gano |
| `checkBenchOut` | `PlayerStateEntity knockedOut, PlayerStateEntity opponent` | `boolean` | Si el Pokemon activo murio Y la banca esta vacia -> el oponente gano |
| `checkDeckOut` | `PlayerStateEntity player` | `boolean` | `deckCardIds.isEmpty()` al momento de robar -> el jugador pierde |
| `handleKnockout` | `PlayerStateEntity attacker, PlayerStateEntity defender, ActiveCardEntity knockedOut` | `void` | Mueve al knocked out a discardPile, roba 1 premio, chequea victoria |

### Logica interna (flujo de `handleKnockout`)
```
1. Mover knockedOut.staticCardId -> defender.discardPile
2. Mover knockedOut.attachedEnergyCount cartas de energia -> defender.discardPile
3. attacker.prizeCardIds.remove(0) -> attacker.hand  (robar 1 premio)
4. Si attacker.prizeCardIds.isEmpty() -> PRIZE_OUT (atacante gana)
5. Si defender.bench.isEmpty() Y defender.activePokemon == null -> BENCH_OUT (defensor pierde)
```

### Excepciones que lanza
- `InvalidMoveException` si se llama con un GameState que ya esta FINISHED

### Buenas practicas
- **No muta el estado directamente** excepto en `handleKnockout` (que es el unico que mueve cartas)
- Los metodos `check*` son puros: solo leen y retornan boolean
- Separar `check*` de `handle*` permite testear las condiciones sin efectos secundarios

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Strategy** | Si (futuro) | Si se quieren agregar condiciones de victoria custom (ej: modos de juego), cada condicion podria ser una estrategia. Para MVP, un simple `if/return` es suficiente |
| Null Object | Si | Retornar `Optional.empty()` cuando no hay victoria es equivalente a un Null Object implicito |

---

## 3. `MoveValidator`

**Paquete:** `services.validation`
**Archivo:** `MoveValidator.java` (modificar stub existente)
**Responsabilidad:** Validar SI una jugada especifica es legal ANTES de ejecutarla. No muta estado.

### Propósito
Actuar como el "guardian de reglas" del juego. Cada accion del jugador pasa por aqui antes de que cualquier service modifique el estado. Si la validacion falla, se lanza `InvalidMoveException` y el estado queda intacto.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `validateIsPlayerTurn` | `GameStateEntity game, String userId` | `void` | ¿Es el turno de este jugador? |
| `validatePhase` | `GameStateEntity game, TurnPhase requiredPhase` | `void` | ¿El juego esta en la fase correcta? |
| `validatePlayBasicPokemon` | `GameStateEntity game, String userId, String cardId` | `void` | ¿Tiene la carta en mano? ¿La banca tiene espacio? ¿La carta es Basica? |
| `validateAttachEnergy` | `GameStateEntity game, String userId, String cardId, String targetInstanceId` | `void` | ¿Ya puso energia este turno? ¿La carta es EnergyCard? ¿El target esta en juego? |
| `validateEvolve` | `GameStateEntity game, String userId, String cardId, String targetInstanceId` | `void` | ¿El target es la pre-evolucion legal? ¿Entro en juego antes de este turno? ¿Es primer turno? |
| `validateRetreat` | `GameStateEntity game, String userId, String benchTargetId` | `void` | ¿Tiene suficiente energia para el retreat cost? ¿La banca no esta vacia? |
| `validateTrainerCard` | `GameStateEntity game, String userId, String cardId` | `void` | ¿Es Supporter? Si es Supporter, ¿ya jugo uno este turno? |
| `validateAttack` | `GameStateEntity game, String userId, int attackIndex` | `void` | ¿Tiene energia suficiente para el ataque? ¿El activo es Pokemon? |
    
### Excepciones que lanza
- `InvalidMoveException` con mensaje descriptivo en cada falla

### Buenas practicas
- **Solo valida, nunca muta** — principio de responsabilidad unica
- Cada metodo lanza una excepcion distinta con mensaje claro para debugging
- Los metodos son `void` — si no lanza excepcion, es valido
- No depende de repositorios, solo lee el `GameStateEntity`

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Guard Clauses** | Si | Cada validacion es un early-return o exception throw. Es el patron natural para validators |
| Chain of Validation | Si (futuro) | Si se quieren encadenar validaciones complejas (ej: primero validar fase, luego recursos, luego reglas), se podria usar Chain of Responsibility. Para MVP, metodos separados es mas claro |

---

## 4. `GameSetupService`

**Paquete:** `services.game`
**Archivo:** `GameSetupService.java` (modificar stub existente)
**Responsabilidad:** Ejecutar la inicializacion automatizada de la partida cuando ambos jugadores estan conectados.

### Propósito
Implementar la Fase II del GAME_SPEC.md (SETUP). Todo es automatizado sin intervencion del jugador: shuffle, draw 7, mulligan, prize cards, seleccion de primer jugador.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `executeSetup` | `GameStateEntity game` | `void` | Orquesta todo el SETUP secuencialmente |
| `shuffleDeck` | `List<String> deckCardIds` | `List<String>` | Fisher-Yates shuffle, retorna nueva lista barajada |
| `drawInitialHand` | `PlayerStateEntity player, int count` | `void` | Roba `count` cartas del tope del deck a la mano |
| `hasBasicPokemon` | `PlayerStateEntity player, CardCacheManager cache` | `boolean` | ¿La mano tiene al menos 1 Pokemon con stage=BASIC? |
| `applyMulligan` | `PlayerStateEntity player, PlayerStateEntity opponent, CardCacheManager cache` | `int` | Retorna cantidad de mulligans aplicados |
| `placePrizeCards` | `PlayerStateEntity player` | `void` | Saca las primeras 6 cartas del deck -> prizeCardIds |
| `selectFirstPlayer` | `String player1Id, String player2Id` | `String` | Aleatorio 50/50 entre los dos |

### Flujo de `executeSetup`
```
1. Para cada jugador:
   a. barajar(mazo)
   b. robar(7 cartas)
   c. while (!tienePokemonBasico): mulligan += 1, barajar, robar 7
   d. placingPrizeCards()
2. Para cada jugador:
   a. Si tuvo mulligans, oponente roba mulligan x 1 carta extra
3. turnPlayerId = selectFirstPlayer()
4. game.phase = ACTIVE_PLAY
5. game.turnPhase = DRAW_CARD
6. game.turnExpiresAt = now + TURN_TIMEOUT_SECONDS
7. guardar en repository
```

### Excepciones
- `InvalidMoveException` si el game no esta en fase SETUP

### Buenas practicas
- **Inmutabilidad**: `shuffleDeck` retorna nueva lista, no muta la original
- **Testeable**: cada metodo es independiente y testeable con mocks
- El mulligan es un loop controlado con tope maximo (evitar loops infinitos)

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Template Method** | Si | El flujo de `executeSetup` define una secuencia fija de pasos. Cada paso es un metodo privado. Si en el futuro se quieren variaciones (ej: modo rapido sin mulligan), se puede usar Template Method con hooks |
| **Builder** | No | No aplica aqui |

---

## 5. `TurnService`

> **Cambios v2:** Retorna `GameStateDTO` en todos sus métodos públicos. Procesamiento de estados alterados inline (ya no delega a `StatusEffectService`, eliminado). Resetea flags de turno (`energyAttachedThisTurn`, etc.) en `executeBetweenTurns()`.

**Paquete:** `services.game`
**Archivo:** `TurnService.java`
**Responsabilidad:** Controlar la maquina de estados de turnos (FSM). Determinar que fase es la siguiente y ejecutar transiciones automaticas.

### Propósito
Actuar como el "semaforo" del juego. Maneja las 4 sub-fases del turno (DRAW_CARD -> MAIN_ACTION -> ATTACK_EXECUTION -> BETWEEN_TURNS) y las transiciones entre ellas. Tambien maneja timeouts.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `executeDrawCard` | `GameStateEntity game, String userId` | `GameStateEntity` | Robo obligatorio del inicio de turno. Si mazo vacio -> DECK_OUT |
| `transitionToMainAction` | `GameStateEntity game` | `GameStateEntity` | Transicion automatica post-draw |
| `transitionToAttack` | `GameStateEntity game` | `GameStateEntity` | Transicion cuando jugador declara ataque |
| `executeBetweenTurns` | `GameStateEntity game` | `GameStateEntity` | Procesa estados alterados, cambia turno, resetea timer |
| `handleTimeout` | `GameStateEntity game` | `GameStateEntity` | Auto-skip cuando timer expira |
| `isPlayerTurn` | `GameStateEntity game, String userId` | `boolean` | ¿Es el turno de este jugador? |
| `getCurrentPhase` | `GameStateEntity game` | `TurnPhase` | Retorna la fase actual |

### Flujo de `executeDrawCard`
```
1. Si game.turnPhase != DRAW_CARD -> lanzar InvalidMoveException
2. Si deckCardIds.isEmpty() -> victoria DECK_OUT para este jugador
3. Robar primera carta del deck -> hand (crear ActiveCard con instanceId UUID)
4. game.turnPhase = MAIN_ACTION
5. game.turnExpiresAt = now + TURN_TIMEOUT_SECONDS
6. retornar game
```

### Flujo de `executeBetweenTurns`
```
1. StatusEffectService.processBetweenTurns(playerActivo)
2. VictoryConditionService.checkAfterAction(game)
3. Si hay victoria -> game.phase = FINISHED, retornar
4. Intercambiar turnPlayerId -> oponente
5. game.turnPhase = DRAW_CARD
6. game.turnExpiresAt = now + TURN_TIMEOUT_SECONDS
7. guardar en repository
8. retornar game
```

### Excepciones
- `InvalidMoveException` si se intenta una transicion invalida (ej: atacar en DRAW_CARD)

### Buenas practicas
- **No validacion de jugadas** — eso es trabajo de MoveValidator. TurnService solo gestiona fases
- Cada transicion guarda el estado en repository
- El timeout se maneja con `Instant` del servidor, no con `System.currentTimeMillis()`

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **State** | Si (recomendado) | Cada `TurnPhase` podria ser una clase con su propio comportamiento. `TurnService` delega a la fase actual. Ejemplo: `DrawPhase.execute(context)`, `MainActionPhase.execute(context)`. Esto elimina los `if/switch` sobre la fase y hace que agregar nuevas fases sea extensible sin modificar codigo existente (Open/Closed Principle) |
| **Finite State Machine** | Si | El conjunto de fases y transiciones es una FSM. Se puede modelar como un mapa de transiciones: `Map<TurnPhase, Set<TurnPhase>>` que define que fases son alcanzables desde cada una |

**Recomendacion concreta**: Implementar con **State Pattern** si el equipo tiene experiencia con POO. Si no, un simple `switch` en cada metodo es perfectamente valido para un MVP.

---

## 6. `MainActionService`

**Paquete:** `services.game`
**Archivo:** `MainActionService.java` (modificar stub existente)
**Responsabilidad:** Ejecutar las acciones interactivas del jugador durante la fase MAIN_ACTION.

### Propósito
Orquestar cada tipo de accion que el jugador puede realizar en su turno: jugar Pokemon basico, unir energia, evolucionar, jugar Trainer, declarar ataque. Cada accion pasa por MoveValidator primero, luego se ejecuta, luego se chequea victoria.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `playBasicPokemon` | `GameStateEntity game, String userId, String cardId` | `GameStateEntity` | Mueve un Pokemon Basico de mano -> banca |
| `attachEnergy` | `GameStateEntity game, String userId, String cardId, String targetInstanceId` | `GameStateEntity` | Une 1 EnergyCard de mano a un Pokemon en juego |
| `evolvePokemon` | `GameStateEntity game, String userId, String cardId, String targetInstanceId` | `GameStateEntity` | Reemplaza un Pokemon en juego por su evolucion |
| `playTrainerCard` | `GameStateEntity game, String userId, String cardId` | `GameStateEntity` | Activa efecto de Trainer, mueve a discardPile |
| `declareAttack` | `GameStateEntity game, String userId, int attackIndex` | `GameStateEntity` | Transiciona a ATTACK_EXECUTION |

### Logica de cada metodo

**playBasicPokemon:**
```
1. MoveValidator.validatePlayBasicPokemon(game, userId, cardId)
2. Buscar cardId en player.hand
3. Verificar que stage == "BASIC"
4. Crear ActiveCard(instanceId=UUID, staticCardId=cardId, damageCounters=0, attachedEnergyCount=0, statusConditions=[])
5. Agregar a player.bench
6. Remover de player.hand
7. VictoryConditionService.checkAfterAction(game)
```

**attachEnergy:**
```
1. MoveValidator.validateAttachEnergy(game, userId, cardId, targetInstanceId)
2. Buscar EnergyCard en player.hand
3. Buscar ActiveCard target en hand/bench/activePokemon
4. target.attachedEnergyCount += 1
5. Remover EnergyCard de player.hand -> player.discardPile
6. Marcar flag: energyAttachedThisTurn = true
```

**evolvePokemon:**
```
1. MoveValidator.validateEvolve(game, userId, cardId, targetInstanceId)
2. Buscar target ActiveCard en bench o activePokemon
3. Crear nueva ActiveCard con same instanceId pero nuevo staticCardId
4. Conservar: damageCounters, attachedEnergyCount
5. Limpiar: statusConditions = [] (regla: evolucion cura estados)
6. Reemplazar target por la nueva ActiveCard
```

**playTrainerCard:**
```
1. MoveValidator.validateTrainerCard(game, userId, cardId)
2. Buscar TrainerCard en player.hand
3. Aplicar efecto segun effectType (ITEM/SUPPORTER/STADIUM)
4. Mover carta a player.discardPile
5. Si es SUPPORTER: marcar flag supporterPlayedThisTurn = true
```

### Excepciones
- `InvalidMoveException` — todas las validaciones fallidas
- `GameNotFoundException` — si el game no existe

### Buenas practicas
- Cada metodo es transaccional (`@Transactional`)
- **Flag pattern**: usar booleanos `energyAttachedThisTurn`, `supporterPlayedThisTurn` en PlayerState para controlar limites por turno
- Las flags se resetean en `TurnService.executeBetweenTurns()`
- No anidar transacciones

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Command** | Si (futuro) | Cada accion podria ser un objeto Command (PlayPokemonCommand, AttachEnergyCommand, etc.) con `execute()` y `undo()`. Util para historial de jugadas y undo. Para MVP, metodos directos son suficientes |
| **Template Method** | Si | Todas las acciones siguen el mismo molde: validate -> execute -> checkVictory. Se podria definir un template en la superclase |

---

## 7. `PokemonSwitchService`

**Paquete:** `services.game`
**Archivo:** `PokemonSwitchService.java` (modificar stub existente)
**Responsabilidad:** Gestionar el retiro del Pokemon activo y su reemplazo por uno de la banca.

### Propósito
Implementar la mecanica de retiro (REGLA-08 del GAME_SPEC). El retiro no es gratis: el jugador debe pagar un coste de energia descartando energias unidas al Pokemon activo.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `retreat` | `GameStateEntity game, String userId, String benchTargetId` | `GameStateEntity` | Ejecuta el retiro completo |
| `payRetreatCost` | `PlayerStateEntity player, ActiveCardEntity active` | `void` | Descarta energias segun retreatCost |
| `validateRetreatConditions` | `GameStateEntity game, String userId` | `void` | Valida si puede retirar |
| `swapPositions` | `PlayerStateEntity player, ActiveCardEntity benchTarget` | `void` | Intercambia active <-> bench |

### Flujo de `retreat`
```
1. MoveValidator.validateRetreat(game, userId, benchTargetId)
2. active = player.activePokemon
3. retreatCost = lookupCard(active.staticCardId).convertedRetreatCost
4. Si active.attachedEnergyCount < retreatCost -> InvalidMoveException
5. payRetreatCost(player, active)  // attachedEnergyCount -= retreatCost, energia -> discard
6. active.statusConditions.clear()  // regla: bajar a banca cura estados
7. swapPositions(player, benchTarget)
8. VictoryConditionService.checkAfterAction(game)
```

### Flujo de `swapPositions`
```
1. temp = player.activePokemon
2. player.activePokemon = benchTarget
3. player.bench.remove(benchTarget)
4. player.bench.add(temp)
5. temp.zone = BENCH
6. player.activePokemon.zone = ACTIVE
```

### Buenas practicas
- El costo de retirada es un `int` (convertedRetreatCost), no la lista de retreatCost
- Limpiar status conditions al bajar a banca es una REGLA del juego, no un bug
- No se puede retirar si la banca esta vacia

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| No se necesita patron especial | -- | Es una operacion atomica simple. Un service con metodos claros es suficiente |

---

## 8. `DamageCalculationService`

**Paquete:** `services.game.engine` (subpaquete nuevo)
**Archivo:** `DamageCalculationService.java` (nuevo)
**Responsabilidad:** Calcular el danio final de un ataque pasando por un pipeline de 7 pasos estrictos.

### Propósito
Separar el calculo matematico del danio de la orquestacion del ataque. Esta clase es **pura**: recibe datos, retorna un resultado, **no muta el estado del juego**.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `calculate` | `ActiveCardEntity attacker, ActiveCardEntity defender, Attack attack, GameStateEntity game` | `DamageResult` | Pipeline completo de 7 pasos |
| `validateEnergyCost` | `ActiveCardEntity attacker, Attack attack` | `boolean` | ¿Tiene energia suficiente? |
| `checkStatusAbort` | `ActiveCardEntity attacker` | `StatusCheckResult` | ASLEEP/PARALYZED -> abort; CONFUSED -> coin flip |
| `calculateWeaknessMultiplier` | `PokemonCard attackerCard, PokemonCard defenderCard` | `int` | 2 si debil, 1 si no |
| `calculateResistanceReduction` | `PokemonCard attackerCard, PokemonCard defenderCard` | `int` | -20 (o valor de carta) si resistente, 0 si no |
| `applyTypeModifiers` | `int baseDamage, int weaknessMultiplier, int resistanceReduction` | `int` | formula: (base * weakness) - resistance |
| `convertToCounters` | `int finalDamage` | `int` | `finalDamage / DAMAGE_PER_COUNTER` |

### Pipeline de `calculate` (7 pasos)

```
Paso 1: validateEnergyCost(attacker, attack)
  -> Si false: return DamageResult(failed, "Insufficient energy")

Paso 2: checkStatusAbort(attacker)
  -> ASLEEP o PARALYZED: return DamageResult(failed, "Pokemon cannot attack")
  -> CONFUSED: coin flip
    -> Cruz (fallo): attacker.damageCounters += 3, return DamageResult(selfDamage, "Confusion self-damage")
    -> Cara: continuar

Paso 3: baseDamage = attack.baseDamage

Paso 4: weaknessMultiplier = calculateWeaknessMultiplier(attackerCard, defenderCard)

Paso 5: resistanceReduction = calculateResistanceReduction(attackerCard, defenderCard)

Paso 6: finalDamage = applyTypeModifiers(baseDamage, weaknessMultiplier, resistanceReduction)
  -> Si finalDamage < 0: finalDamage = 0

Paso 7: counters = convertToCounters(finalDamage)

return DamageResult(success, counters, finalDamage, ...)
```

### Clase auxiliar: `DamageResult` (nuevo DTO)

```java
@Data @Builder
public class DamageResult {
    private boolean success;
    private int damageCounters;    // contadores a aplicar
    private int finalDamage;       // danio numerico
    private String failureReason;  // razon si fallo
    private boolean selfDamage;    // si el atacante se danio (confusion)
}
```

### Buenas practicas
- **Clase pura** — no tiene dependencias de repositorios ni muta estado externo
- **Testeable** — se puede testear con datos hardcodeados sin mocks de Spring
- Cada paso del pipeline es un metodo separado y testeable individualmente
- La confusion usa coin flip determinista (basado en timestamp o hash) para testing

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Chain of Responsibility** | Si (recomendado) | Cada paso del pipeline es un "handler" en una cadena. Si un paso falla, la cadena se corta. Si se quieren agregar pasos (ej: efectos de trainer), se agrega un handler sin modificar los existentes |
| **Pipeline** | Si | Similar a Chain pero mas secuencial: cada paso transforma el resultado y lo pasa al siguiente. Mas simple que Chain para este caso |
| **Strategy** | Si (futuro) | Los modificadores de tipo (weakness/resistance) podrian ser estrategias intercambiables |

**Recomendacion concreta**: Para este caso, **Pipeline pattern** es mas simple y directo que Chain of Responsibility. Un simple loop sobre una lista de `DamageStep` funcionaria bien:

```java
interface DamageStep {
    DamageResult process(DamageContext context);
}
// Steps: EnergyCheckStep, StatusCheckStep, BaseDamageStep, WeaknessStep, ResistanceStep, ModifierStep, ApplyStep
```

---

## 9. `StatusEffectService` — **_DELETED_**

> **NOTA:** Este servicio fue **eliminado** porque operaba sobre el modelo de dominio `ActiveCard` pero nunca fue anotado con `@Service` ni inyectado por ningún consumidor. Su lógica fue **inlineada** directamente en `TurnService.processStatusEffects()`, que trabaja con `ActiveCardEntity` (JPA entity) en lugar del modelo de dominio. Ver `BE/agents/decisions.md` ADR #19.

**Paquete:** ~~`services.game.engine`~~ (eliminado)
**Archivo:** ~~`StatusEffectService.java`~~ (eliminado)
**Responsabilidad:** ~~Procesar las condiciones de estado alterado al final de cada turno (BETWEEN_TURNS).~~

### Propósito
Implementar la mecanica de estados alterados del Pokemon TCG: Poisoned, Burned, Asleep, Paralyzed, Confused. Cada estado tiene efectos diferentes que se procesan en orden fijo.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `processBetweenTurns` | `PlayerStateEntity player, CardCacheManager cache` | `void` | Procesa TODOS los Pokemon del jugador (active + bench) |
| `processCard` | `ActiveCardEntity card, CardCacheManager cache` | `void` | Procesa un solo Pokemon |
| `applyPoisoned` | `ActiveCardEntity card` | `void` | +1 contador de danio |
| `applyBurned` | `ActiveCardEntity card` | `void` | +2 contadores, moneda -> si cara, curar |
| `applyAsleep` | `ActiveCardEntity card` | `void` | Moneda -> si cara, despertar |
| `applyParalyzed` | `ActiveCardEntity card` | `void` | Remover paralisis al final del turno |
| `applyConfused` | `ActiveCardEntity card` | `void` | Solo se resuelve al ATACAR (no entre turnos) |
| `addStatus` | `ActiveCardEntity card, CardState status` | `void` | Agrega estado respetando exclusividad |
| `removeStatus` | `ActiveCardEntity card, CardState status` | `void` | Remueve un estado especifico |
| `clearAllStatus` | `ActiveCardEntity card` | `void` | Limpia todos los estados |

### Orden fijo de procesamiento (BETWEEN_TURNS)
```
1. POISONED  -> +1 contador (10 danio)
2. BURNED    -> +2 contadores (20 danio), moneda:
                  cara -> removeStatus(BURNED)
                  cruz -> permanece quemado
3. ASLEEP    -> moneda:
                  cara -> removeStatus(ASLEEP)
                  cruz -> permanece dormido
4. PARALYZED -> removeStatus(PARALYZED)  // dura exactamente 1 turno
```

### Reglas de exclusividad
- ASLEEP, PARALYZED y CONFUSED son **excluyentes**: si uno se aplica, los otros se borran
- POISONED y BURNED son **acumulables**: pueden coexistir con cualquier estado
- Al evolucionar un Pokemon, TODOS los estados se limpian

### Coin flip
- Usar `ThreadLocalRandom.current().nextBoolean()` para simular moneda
- Para testing: inyectar un `Supplier<Boolean>` configurable

### Buenas practicas
- **Orden fijo importa** — el orden de procesamiento afecta el resultado (ej: poisoned primero, burned segundo)
- Procesar TODOS los Pokemon del jugador (active + bench), no solo el activo
- La confusion NO se procesa entre turnos, solo al atacar
- Testear cada estado de forma aislada

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Strategy** | Si (recomendado) | Cada estado podria ser una estrategia: `StatusEffect` interface con `process(ActiveCard, CardCacheManager)`. Las implementaciones: `PoisonedEffect`, `BurnedEffect`, etc. Facilita agregar nuevos estados sin modificar codigo existente |
| **Template Method** | Si | El flujo de `processBetweenTurns` define el orden, y cada estado es un paso sobreescrito |
| **Null Object** | Si | Si un Pokemon no tiene estados, `processCard` no hace nada (implicito con empty list) |

**Recomendacion concreta**: **Strategy pattern** es ideal aqui. Cada estado es una clase que implementa una interfaz comun:

```java
interface StatusProcessor {
    CardState getStatus();
    void process(ActiveCardEntity card);
    boolean isCumulative(); // true = puede coexistir, false = excluyente
}
```

---

## 10. `AttackService`

> **Cambios v2:** Retorna `GameStateDTO` en lugar de `GameStateEntity` (ver ADR #17). Injecta `GenericMapper` para mapeo interno. Las victorias se verifican inline con entities (PRIZE_OUT, BENCH_OUT). Ya no usa `StatusEffectService` (eliminado) ni `VictoryConditionService` (opera con modelos de dominio). Ver ADR #19.

**Paquete:** `services.game`
**Archivo:** `AttackService.java`
**Responsabilidad:** Orquestar el flujo completo de un ataque: validacion -> calculo -> aplicacion -> knockout -> premios -> victoria.

### Propósito
Actuar como el "general" del combate. Coordina MoveValidator, DamageCalculationService, VictoryConditionService y el cambio de fase. No calcula danio directamente — delega a DamageCalculationService.

### Metodos

| Metodo | Parametros | Retorna | Descripcion |
|--------|-----------|---------|-------------|
| `executeAttack` | `GameStateEntity game, String userId, int attackIndex` | `GameStateEntity` | Orquesta todo el flujo de ataque |
| `applyDamage` | `ActiveCardEntity defender, DamageResult result` | `void` | Aplica los contadores de danio al defensor |
| `resolveKnockout` | `GameStateEntity game, ActiveCardEntity defender, String defenderPlayerId, String attackerPlayerId` | `boolean` | Si hay KO: descarte, premio, chequeo victoria |
| `promoteFromBench` | `PlayerStateEntity defender` | `void` | Si active murio y hay bench, promover al siguiente |

### Flujo de `executeAttack`
```
1. game.turnPhase = ATTACK_EXECUTION
2. MoveValidator.validateAttack(game, userId, attackIndex)
3. attacker = player.activePokemon
4. defender = opponent.activePokemon
5. attack = lookupCard(attacker.staticCardId).attacks[attackIndex]
6. result = DamageCalculationService.calculate(attacker, defender, attack, game)
7. Si !result.isSuccess() -> lanzar InvalidMoveException o retornar sin efecto
8. applyDamage(defender, result)
9. knockout = resolveKnockout(game, defender, opponentId, attackerId)
10. Si !knockout -> TurnService.executeBetweenTurns(game)
11. retornar game
```

### Flujo de `resolveKnockout`
```
1. defenderHP = lookupCard(defender.staticCardId).hp
2. currentDamage = defender.damageCounters * DAMAGE_PER_COUNTER
3. Si currentDamage < defenderHP -> return false (no KO)
4. KO:
   a. Mover defender -> opponent.discardPile
   b. Mover attachedEnergyCount energias -> opponent.discardPile
   c. opponent.activePokemon = null
   d. promoteFromBench(opponent)  // si hay bench, promover; si no, BENCH_OUT
   e. attacker.prizeCardIds.remove(0) -> attacker.hand
   f. check prizeOut, benchOut
   g. game.phase = FINISHED si hay victoria
   h. return true
```

### Excepciones
- `InvalidMoveException` si el ataque no es valido
- `GameNotFoundException` si el game no existe

### Buenas practicas
- **Delegacion** — DamageCalculationService calcula, AttackService orquesta
- **Transaccional** — todo el flujo de ataque es una transaccion atomica
- Si hay KO, el flujo continua (promover bench, robar premio) hasta que se resuelva todo
- El `promoteFromBench` debe manejar el caso de que no queden Pokemon (BENCH_OUT)

### Patrones de diseno
| patron | Aplicable | Recomendacion |
|--------|-----------|---------------|
| **Facade** | Si | AttackService es un Facade simplificado del subsistema de combate. El controller solo habla con AttackService, no con DamageCalculationService directamente |
| **Mediator** | Si | AttackService media entre MoveValidator, DamageCalculationService, VictoryConditionService y TurnService. Reduce acoplamiento entre estos componentes |

---

## 11. `GameService` (modificacion)

**Paquete:** `services.game`
**Archivo:** `GameService.java` (modificar existente)
**Responsabilidad:** Agregar wiring de GameSetupService al joinGame.

### Cambios requeridos

1. **Inyectar** `GameSetupService` en el constructor
2. **En `joinGame()`**: despues de `entity.setPhase(GamePhase.SETUP)`, llamar a `gameSetupService.executeSetup(entity)`
3. **En `concede()`**: considerar si se necesita pasar el GameState model (no solo entity) para que VictoryConditionService funcione

### Nota sobre GameStateEntity vs GameState model
Actualmente `GameService` trabaja con `GameStateEntity` (JPA). Los services del engine trabajan con `GameState` (model POJO). Se necesita un **mapper** entre ambos. Opciones:
- Usar `GenericMapper` que ya existe
- Crear un `GameStateMapper` especifico

---

## 12. `GameController` (modificacion)

**Paquete:** `controllers.game`
**Archivo:** `GameController.java` (modificar existente)
**Responsabilidad:** Conectar los endpoints stub a los services reales.

### Endpoints a implementar

| Endpoint | Service | Metodo |
|----------|---------|--------|
| `POST /{gameId}/start` | `GameSetupService` | `executeSetup(gameId)` |
| `POST /{gameId}/moves/draw` | `TurnService` | `executeDrawCard(gameId, userId)` |
| `POST /{gameId}/moves/play` | `MainActionService` | `playBasicPokemon / attachEnergy / evolvePokemon / playTrainerCard` |
| `POST /{gameId}/moves/attack` | `AttackService` | `executeAttack(gameId, userId, attackIndex)` |
| `POST /{gameId}/moves/switch` | `PokemonSwitchService` | `retreat(gameId, userId, benchTargetId)` |

### DTOs de request nuevos necesarios

| DTO | Campos |
|-----|--------|
| `DrawCardRequestDTO` | `userId` |
| `PlayCardRequestDTO` | `userId, cardId, actionType (PLAY_BASIC/ATTACH_ENERGY/EVOLVE/TRAINER), targetInstanceId?` |
| `AttackRequestDTO` | `userId, attackIndex` |
| `SwitchRequestDTO` | `userId, benchTargetInstanceId` |

---

## RESUMEN: PATRONES DE DISEÑO POR CLASE

| Clase | Patron recomendado | Prioridad |
|-------|-------------------|-----------|
| `GameConstants` | Constant Object | Base |
| `VictoryConditionService` | Strategy (futuro) | Baja |
| `MoveValidator` | Guard Clauses | Media |
| `GameSetupService` | Template Method | Media |
| `TurnService` | **State Pattern** | **Alta** |
| `MainActionService` | Command (futuro) | Baja |
| `PokemonSwitchService` | Ninguno especial | -- |
| `DamageCalculationService` | **Pipeline / Chain of Responsibility** | **Alta** |
| `StatusEffectService` | **Strategy** | **Alta** |
| `AttackService` | Facade + Mediator | Media |

### Patrones GoF identificados

**Creacionales:**
- **Builder** — ya usado en DTOs con `@Builder` de Lombok

**Estructurales:**
- **Facade** — AttackService como fachada del subsistema de combate
- **Adapter** — GenericMapper como adaptador Entity <-> Model

**De comportamiento:**
- **State** — TurnService para FSM de fases de turno
- **Strategy** — StatusEffectService para procesadores de estado
- **Chain of Responsibility / Pipeline** — DamageCalculationService para pasos de calculo
- **Command** — (futuro) para historial de jugadas y undo
- **Mediator** — AttackService como mediador entre componentes de combate
