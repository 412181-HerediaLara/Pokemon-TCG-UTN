# Resumen TPI — Pokémon TCG Clone (Frontend Angular)

> Proyecto académico: Programación 3, UTN-FRC. Clone de Pokémon TCG con Angular 22, TypeScript ~6.0, signals, standalone components.

---

## Tabla de Contenidos

1. [Arquitectura General](#1-arquitectura-general)
2. [Configuración de la App](#2-configuración-de-la-app)
3. [Rutas y Navegación](#3-rutas-y-navegación)
4. [Modelos y Tipos](#4-modelos-y-tipos)
5. [Servicios Shared](#5-servicios-shared)
6. [Servicios Core](#6-servicios-core)
7. [Servicios Feature](#7-servicios-feature)
8. [Interceptores y Guards](#8-interceptores-y-guards)
9. [Componentes Shared](#9-componentes-shared)
10. [Componentes Feature — Pokedex (Home)](#10-componente-pokedex-home)
11. [Componentes Feature — Auth](#11-componente-auth)
12. [Componentes Feature — Profile](#12-componente-profile)
13. [Componentes Feature — Lobby](#13-componente-lobby)
14. [Componentes Feature — Deck Builder](#14-componente-deck-builder)
15. [Componentes Feature — Deck Selection](#15-componente-deck-selection)
16. [Componentes Feature — Card Viewer](#16-componente-card-viewer)
17. [Componentes Feature — Friend List](#17-componente-friend-list)
18. [Componentes Feature — Match History](#18-componente-match-history)
19. [Componentes Feature — Match Result](#19-componente-match-result)
20. [Componentes Feature — Rulebook](#20-componente-rulebook)
21. [Componentes Feature — Who's That Pokémon](#21-componente-whos-that-pokemon)
22. [Componentes Feature — Gameboard](#22-componente-gameboard)
23. [Componentes Feature — Settings](#23-componente-settings)
24. [Directivas](#24-directivas)
25. [Pipes](#25-pipes)
26. [Utilidades](#26-utilidades)
27. [Mapa de Relaciones Servicios ↔ Componentes](#27-mapa-de-relaciones)

---

## 1. Arquitectura General

```
src/app/
├── core/                  # Componentes, servicios e interceptores de infraestructura
│   ├── components/        # NotificationComponent
│   ├── interceptors/      # jwt.interceptor, error.interceptor
│   ├── guards/            # auth.guard
│   └── services/          # NotificationService
├── shared/                # Componentes, servicios y modelos reutilizables
│   ├── components/        # HoloCard, LazyImage, PokeballLoader, PokeballHome
│   ├── models/            # card.models.ts, menu.models.ts
│   ├── services/          # ApiService, AuthService, AudioService, etc.
│   └── utils/             # color.utils.ts
├── features/              # Módulos de funcionalidad
│   ├── pokedex/           # Home / Menú principal (PokedexPage + GameMenuService)
│   ├── auth/              # Login / Registro
│   ├── profile/           # Perfil de usuario
│   ├── lobby/             # Salas de espera / Matchmaking
│   ├── deck-builder/      # Constructor de mazos
│   ├── deck-selection/    # Selección de mazo
│   ├── card-viewer/       # Navegador de cartas
│   ├── friend-list/       # Lista de amigos
│   ├── match-history/     # Historial de partidas
│   ├── match-result/      # Resultado de partida
│   ├── rulebook/          # Libro de reglas
│   ├── whosthatpokemon/   # Mini-juego "¿Quién es ese Pokémon?"
│   ├── gameboard/         # Tablero de juego en tiempo real
│   └── settings/          # Configuración
└── app.routes.ts          # Definición de rutas
    app.config.ts          # Configuración de providers
    app.ts                 # Componente raíz
```

**Convenciones clave:**
- **Standalone components** (sin NgModules) — Angular 22
- **Signals** para estado reactivo (`signal()`, `computed()`, `effect()`)
- **OnPush** change detection en todos los componentes
- **`input()` / `output()`** functions (no decorators)
- **`inject()`** para inyección de dependencias (no constructor injection)
- **Lazy loading** en todas las rutas
- **`@ngx-translate`** para internacionalización

---

## 2. Configuración de la App

### `app.config.ts`
Configuración central de la aplicación Angular:

| Provider | Función |
|----------|---------|
| `GlobalErrorHandler` | Captura errores no manejados, loguea a console |
| `APP_INITIALIZER` | Ejecuta `AuthService.init()` al arrancar para validar token |
| `provideHttpClient` | Configura HTTP con interceptores JWT y de errores |
| `provideZoneChangeDetection` | Coalescing de eventos para mejor rendimiento |
| `provideRouter` | Registra las rutas de `app.routes.ts` |
| `provideTranslateService` | Idioma por defecto: `en`, carga desde `./assets/i18n/*.json` |

### `app.ts` (Componente Raíz)
- **Selector:** `app-root`
- **Función:** Punto de entrada de la aplicación. Carga `RouterOutlet` y `NotificationComponent`.
- **Constructor:** Inyecta `StorageService` y `TranslateService`. Si hay un idioma guardado en localStorage distinto a `'en'`, lo aplica.

---

## 3. Rutas y Navegación

### `app.routes.ts`

| Ruta | Componente | Guard | Descripción |
|------|-----------|-------|-------------|
| `''` | `PokedexPage` | — | Home / Menú principal (Pokédex 3D) |
| `'pokedex'` | Redirige a `''` | — | Alias del home |
| `'gameboard'` | `Gameboard` | `authGuard` | Tablero de juego en tiempo real |
| `'deck-builder'` | `DeckBuilder` | `authGuard` | Constructor de mazos |
| `'rules'` | `Rulebook` | `authGuard` | Libro de reglas |
| `'card-viewer'` | `CardViewer` | — | Navegador de cartas (público) |
| `'whosthatpokemon'` | `WhosThatPokemon` | — | Mini-juego (público) |
| `'lobby'` | `Lobby` | `authGuard` | Salas de espera |
| `'**'` | Redirige a `''` | — | Catch-all |

**Todas las rutas usan lazy loading** via `loadComponent`.

---

## 4. Modelos y Tipos

### `card.models.ts` — Modelo de Carta

```typescript
interface Card {
  id: string;           // ID único (ej: "sv3pt5-1")
  name: string;         // Nombre de la carta
  nameLower: string;    // Nombre en minúsculas (para búsquedas)
  supertype: 'POKEMON' | 'TRAINER' | 'ENERGY';
  rarity: string;       // "Common", "Rare Holo", etc.
  hp?: number;          // Solo para Pokémon
  pokemonType?: string; // Tipo de energía del Pokémon
  stage?: string;       // "BASIC", "STAGE_1", "STAGE_2"
  evolvesFrom?: string; // Nombre del Pokémon del que evoluciona
  retreatCost?: number; // Coste de retirada
  energyType?: string;  // Tipo de energía (solo cartas Energy)
  effectType?: string;  // Tipo de efecto (solo Trainers: "TOOL", "SUPPORTER", "STADIUM")
  text?: string;        // Texto descriptivo
  attacks?: CardAttack[];
  weaknesses?: WeakResistance[];
  resistances?: WeakResistance[];
  imageSmall?: string;  // URL de imagen pequeña
  imageLarge?: string;  // URL de imagen grande (hires)
}

interface CardAttack {
  name: string;
  cost: string[];       // Array de tipos de energía requeridos
  damage: string;       // Daño como string (ej: "120")
  text: string;         // Texto del ataque
}

interface WeakResistance {
  type: string;         // Tipo de energía
  value: string;        // Valor (ej: "x2", "-20")
}
```

### `menu.models.ts` — Modelos de UI

| Interfaz | Descripción |
|----------|-------------|
| `MenuItem` | Elemento del menú lateral (id, label, icon, route, enabled) |
| `ScreenType` | Union type de todas las pantallas posibles del Pokédex |
| `ScreenContent` | Tipo + datos de la pantalla actual |
| `MenuState` | Estado del menú (sección actual, índice, modal de idioma, foco) |
| `Deck` | Mazo del usuario (id, nombre, cantidad de cartas, distribución de energía) |
| `EnergyDistribution` | Tipo de energía + porcentaje |
| `RuleSection` | Sección del reglamento (título, contenido, icono) |
| `ProfileData` | Datos del perfil (username, avatar, rank, stats) |
| `SettingsData` | Configuración (volúmenes, resolución, email) |
| `LobbyRoom` | Sala de espera (gameId, hostId, matchCode, jugadores, fase) |
| `MatchEntry` | Entrada del historial (resultado, oponente, duración, fecha) |
| `MatchHistoryData` | Array de `MatchEntry[]` |
| `MatchResultData` | Resultado de partida (victoria, condición, duración, daño, rondas) |
| `Language` | Idioma (código, nombre, bandera) |

### `gameboard.types.ts` — Tipos del Tablero de Juego

#### Enums

| Enum | Valores | Descripción |
|------|---------|-------------|
| `GamePhase` | `AWAITING_PLAYERS`, `SETUP`, `ACTIVE_PLAY`, `FINISHED`, `CANCELLED` | Fase general de la partida |
| `TurnPhase` | `DRAW_CARD`, `MAIN_ACTION`, `ATTACK_EXECUTION`, `BETWEEN_TURNS` | Fase del turno actual |
| `CardState` | `ASLEEP`, `BURNED`, `CONFUSED`, `PARALYZED`, `POISONED` | Condiciones de estado |
| `GameEventType` | `GAME_STATE_UPDATE`, `COMBAT_LOG`, `GAME_OVER`, `TURN_START`, `CHAT`, `ERROR`, `INFO` | Tipo de evento WebSocket |
| `VictoryType` | `PRIZE_OUT`, `BENCH_OUT`, `DECK_OUT`, `TIMEOUT`, `CONCEDE` | Tipo de victoria |

#### Interfaces principales

| Interfaz | Descripción |
|----------|-------------|
| `GameStateDTO` | Estado completo de la partida (gameId, fase, turno, jugadores, estadio) |
| `PlayerStateDTO` | Estado de un jugador (pokemon activo, mano, banca, mazo, premios, descarte) |
| `ActiveCardDTO` | Carta en juego (instanceId, staticCardId, daño, energía adjunta, estados, herramienta) |
| `GameOverPayload` | Datos de fin de partida (resultado, razón, gameId) |
| `GameEventMessage` | Mensaje WebSocket (tipo, payload, timestamp) |
| `ChatMessage` | Mensaje de chat (gameId, senderId, message, timestamp) |
| `MatchResultDTO` | Resultado de la partida (ganador, perdedor, tipo victoria, ELO, duración) |
| `CombatLogEntry` | Entrada del log de combate (descripción, fase, turno) |

#### Tipos de acción

| Tipo | Valores |
|------|---------|
| `PlayAction` | `PLAY_BASIC`, `ATTACH_ENERGY`, `EVOLVE`, `TRAINER`, `ATTACH_TOOL` |
| `ActionType` | `EVOLVE`, `ATTACH_ENERGY`, `PLAY_TRAINER`, `RETREAT`, `ATTACK`, `END_TURN`, `USE_ABILITY` |

---

## 5. Servicios Shared

### `ApiService` — Cliente HTTP Principal
**Archivo:** `shared/services/api.service.ts`

Servicio central de comunicación con el backend. Maneja caché de cartas y mazos.

| Método | HTTP | Endpoint | Descripción |
|--------|------|----------|-------------|
| `getDecks(userId?)` | GET | `/api/decks?userId=` | Obtiene mazos del usuario (con caché `shareReplay`) |
| `getDeck(id)` | GET | `/api/decks/:id` | Obtiene un mazo específico |
| `invalidateDecksCache()` | — | — | Limpia el caché de mazos |
| `getAllCards()` | GET | `/api/cards/paginated?page=0&size=1000` | Obtiene todas las cartas crudas (con caché) |
| `getAllCardsMapped()` | — | — | Obtiene cartas mapeadas al modelo `Card` (con caché) |
| `invalidateCardsCache()` | — | — | Limpia el caché de cartas |
| `getLobbyRooms()` | GET | `/api/games/lobby` | Lista de salas de espera |
| `createGame(userId, deckId?)` | POST | `/api/games` | Crea una nueva partida |
| `getGame(gameId)` | GET | `/api/games/:gameId` | Obtiene estado de una partida |
| `cancelGame(gameId, userId)` | DELETE | `/api/games/:gameId` | Cancela una partida |
| `joinGame(gameId, userId, deckId?)` | POST | `/api/games/:gameId/join` | Se une a una partida |
| `setDeck(gameId, userId, deckId)` | POST | `/api/games/:gameId/set-deck` | Asigna un mazo a la partida |
| `leaveGame(gameId, userId)` | POST | `/api/games/:gameId/leave` | Abandona la partida |
| `createDeck(dto)` | POST | `/api/decks` | Crea un nuevo mazo |
| `updateDeck(id, dto)` | PUT | `/api/decks/:id` | Actualiza un mazo |
| `deleteDeck(id)` | DELETE | `/api/decks/:id` | Elimina un mazo |

**Transformadores estáticos:**
- `apiCardToCard(api)`: Convierte `ApiCard` → `Card` (modelo del frontend). Genera URLs de imagen de pokemontcg.io.
- `fromBackendCard(raw)`: Normaliza la respuesta cruda del backend a `ApiCard`.
- `energyCostToArray(energyCost)`: Convierte `{Fire: 2, Water: 1}` → `['Fire', 'Fire', 'Water']`.

### `AuthService` — Autenticación JWT
**Archivo:** `shared/services/auth.service.ts`

| Método | Descripción |
|--------|-------------|
| `init()` | Se ejecuta al arrancar la app (`APP_INITIALIZER`). Valida el token guardado. |
| `login(username, password)` | POST `/api/auth/login` — Guarda tokens en StorageService |
| `register(username, email, password)` | POST `/api/auth/register` — Crea cuenta y guarda tokens |
| `refreshToken()` | POST `/api/auth/refres` — Renueva el access token |
| `validateToken()` | POST `/api/auth/validate` — Valida si el token es válido |
| `logout()` | Limpia todo el estado de autenticación |

**Flujo de auth:**
1. App arranca → `APP_INITIALIZER` llama `init()`
2. `init()` verifica si hay token guardado
3. Si hay token, lo valida con el backend
4. Si es inválido, hace logout
5. Login/Register → guarda `accessToken`, `refreshToken`, `userId` en localStorage

### `StorageService` — Persistencia Local
**Archivo:** `shared/services/storage.service.ts`

Wrapper sobre `localStorage` con signals de Angular para reactividad.

| Signal/Método | Tipo | Descripción |
|---------------|------|-------------|
| `audioMuted` | `signal<boolean>` | Estado de mute del audio |
| `currentLanguage` | `signal<string>` | Idioma seleccionado |
| `zoomLevel` | `signal<number>` | Nivel de zoom del Pokédex |
| `soundVolume` | `signal<number>` | Volumen del sonido |
| `userId` | `signal<string>` | ID del usuario logueado |
| `username` | `signal<string>` | Nombre del usuario |
| `isAuthenticated` | `signal<boolean>` | Si está autenticado |
| `activeGameId` | `signal<string \| null>` | ID de la partida activa |
| `getAccessToken()` | `string \| null` | Obtiene el JWT access token |
| `getRefreshToken()` | `string \| null` | Obtiene el JWT refresh token |
| `clearAuth()` | `void` | Limpia toda la información de auth |

**Prefijo:** Todas las claves se guardan con prefijo `pokedex_`.

### `AudioService` — Sistema de Audio
**Archivo:** `shared/services/audio.service.ts`

Gestiona efectos de sonido y música de fondo usando Web Audio API.

| Método | Descripción |
|--------|-------------|
| `play(type)` | Reproduce un efecto de sonido predefinido |
| `playSound(fileName, volume)` | Reproduce un archivo de sonido específico |
| `playBGM()` / `pauseBGM()` | Controla la música de fondo (loop) |
| `toggleBGM()` | Alterna play/pause de la música |
| `setVolume(level)` | Ajusta el volumen (0-100) |
| `toggleMute()` | Alterna mute general |
| `playPokeCenterSound(fileName, volume)` | Reproduce sonido en loop (para el Deck Builder) |
| `stopPokeCenterSound()` | Detiene el sonido en loop |

**Efectos de sonido disponibles:** `select`, `error`, `transition`, `click`, `button`, `draw`, `attack`, `card_play`, `victory`, `match_created`

### `FriendService` — Sistema de Amigos
**Archivo:** `shared/services/friend.service.ts`

| Método | HTTP | Endpoint | Descripción |
|--------|------|----------|-------------|
| `getFriends()` | GET | `/api/friends` | Lista de amigos |
| `getIncomingRequests()` | GET | `/api/friends/requests` | Solicitudes pendientes |
| `sendRequest(username)` | POST | `/api/friends/request` | Enviar solicitud |
| `acceptRequest(requestId)` | POST | `/api/friends/:id/accept` | Aceptar solicitud |
| `declineRequest(requestId)` | POST | `/api/friends/:id/decline` | Rechazar solicitud |
| `removeFriend(friendshipId)` | DELETE | `/api/friends/:id` | Eliminar amigo |
| `getPublicProfile(userId)` | GET | `/api/friends/users/:id/public-profile` | Ver perfil público |
| `heartbeat()` | POST | `/api/users/heartbeat` | Mantener presencia online |

### `MatchService` — Historial de Partidas
**Archivo:** `shared/services/match.service.ts`

| Método | Descripción |
|--------|-------------|
| `getByPlayerId(playerId)` | GET `/api/match-results/by-player/:id` — Obtiene historial del jugador |

### `UserService` — Perfil de Usuario
**Archivo:** `shared/services/user.service.ts`

| Método | Descripción |
|--------|-------------|
| `getProfile()` | GET `/api/users/me/profile` — Obtiene datos del perfil |
| `updateProfile(data)` | PUT `/api/users/me/profile` — Actualiza perfil (username, email, password, imgUrl) |

### `DeckCodeService` — Exportar/Importar Mazos
**Archivo:** `shared/services/deck-code.service.ts`

| Método | Descripción |
|--------|-------------|
| `exportDeck(deck)` | Convierte un mazo a código Base64 compartible |
| `importDeck(code)` | Decodifica un código Base64 y devuelve array de IDs de cartas |

### `TransitionService` — Animaciones de Navegación
**Archivo:** `shared/services/transition.service.ts`

| Método | Descripción |
|--------|-------------|
| `navigateWithTransition(url)` | Navega con animación de cierre del Pokédex (800ms) + fade (500ms) |
| `returnToMenu()` | Navega al home con la misma animación |

---

## 6. Servicios Core

### `NotificationService` — Notificaciones Toast
**Archivo:** `core/services/notification.service.ts`

| Método | Descripción |
|--------|-------------|
| `success(message)` | Muestra notificación verde (con sonido `select`) |
| `error(message)` | Muestra notificación roja (con sonido `error`) |
| `info(message)` | Muestra notificación azul |
| `dismiss(id)` | Cierra una notificación específica |

Las notificaciones se auto-cierran después de 5 segundos.

---

## 7. Servicios Feature

### `GameWsService` — WebSocket del Juego
**Archivo:** `features/gameboard/services/game-ws.service.ts`

Servicio central del juego en tiempo real. Usa STOMP sobre SockJS.

| Signal | Tipo | Descripción |
|--------|------|-------------|
| `gameState` | `GameStateDTO \| null` | Estado actual de la partida |
| `isConnected` | `boolean` | Si está conectado al WebSocket |
| `gameOver` | `GameOverPayload \| null` | Datos de fin de partida |
| `chatMessages` | `ChatMessage[]` | Mensajes de chat |
| `combatLog` | `CombatLogEntry[]` | Log de combate (últimas 100 entradas) |

| Método | Descripción |
|--------|-------------|
| `connect(gameId, playerId)` | Conecta al WebSocket, se suscribe a colas y topics |
| `disconnect()` | Desconecta y limpia todas las suscripciones |
| `joinGame(gameId, playerId)` | Envía `/app/game.join` |
| `startGame()` | Envía `/app/game.start` |
| `drawCard()` | Envía `/app/game.draw` |
| `playCard(cardInstanceId, actionType, target?)` | Envía `/app/game.play` |
| `attack(attackIndex)` | Envía `/app/game.attack` |
| `retreat(benchTargetInstanceId)` | Envía `/app/game.retreat` |
| `endTurn()` | Envía `/app/game.endTurn` |
| `concede()` | Envía `/app/game.concede` |
| `sendChat(message)` | Envía `/app/game.chat` |
| `getCardImage(staticCardId)` | Genera URL de imagen de pokemontcg.io |

**Suscripciones WebSocket:**
- `/user/queue/game-state` — Eventos privados del usuario
- `/topic/game/:gameId` — Estado compartido de la partida
- `/topic/game/:gameId/chat` — Chat de la partida

**Enriquecimiento de datos:** El servicio enriquece las cartas con `maxHp` y `currentHp` usando un caché de HP precargado.

### `DragDropService` — Sistema de Drag & Drop
**Archivo:** `features/gameboard/services/drag-drop.service.ts`

Gestiona el arrastre de cartas con pointer events.

| Signal | Descripción |
|--------|-------------|
| `payload` | Datos de la carta que se está arrastrando |
| `ghost` | Posición del "fantasma" visual del arrastre |
| `settling` | Si la carta se está animando hacia su destino |

| Método | Descripción |
|--------|-------------|
| `begin(payload, startX, startY)` | Inicia el arrastre |
| `cancel()` | Cancela el arrastre actual |
| `onDragEnd(callback)` | Registra callback para cuando termina un drag |

**Flujo:**
1. `pointerdown` → `begin()` almacena payload
2. `pointermove` → Si supera umbral (6px), activa drag y mueve ghost
3. `pointerup` → Busca `[data-drop]` zone debajo del cursor → emite `drops$`

### `CardTooltipService` — Tooltip de Cartas
**Archivo:** `features/gameboard/services/card-tooltip.service.ts`

| Método | Descripción |
|--------|-------------|
| `show(staticCardId, event)` | Muestra tooltip en posición del mouse |
| `hide()` | Oculta tooltip |
| `move(event)` | Actualiza posición del tooltip |

### `GameMenuService` — Estado del Menú Pokédex
**Archivo:** `features/pokedex/services/game-menu.service.ts`

Gestiona el estado completo del menú principal del Pokédex.

| Signal | Descripción |
|--------|-------------|
| `currentSection` | Sección/pantalla actual |
| `selectedIndex` | Índice del item seleccionado en el menú |
| `showLanguageModal` | Si el modal de idioma está abierto |
| `focusPanel` | Panel con foco: `'menu'` o `'content'` |
| `gameWaitingId` | ID de la partida en espera |
| `decks` | Mazos del usuario |
| `rawCards` | Todas las cartas crudas |

| Método | Descripción |
|--------|-------------|
| `selectPreviousItem()` / `selectNextItem()` | Navega items del menú |
| `selectCurrentItem()` | Selecciona el item actual |
| `openSection(id)` | Abre una sección del menú |
| `focusContent()` / `focusMenu()` / `toggleFocus()` | Cambia foco entre paneles |
| `goBackToMenu()` | Vuelve al menú principal |
| `openGameWaiting(gameId)` | Abre pantalla de espera de partida |
| `cancelWaiting()` | Cancela espera y vuelve a lobbies |
| `openLanguageModal()` / `closeLanguageModal()` | Control del modal de idioma |
| `refreshDecks()` | Recarga mazos del backend |
| `logIn(userId, username)` | Login desde el menú |
| `logOut()` | Logout desde el menú |

**Items del menú (autenticado):** Profile, Friends, Lobbies, Match History, Deck Selection, Card Viewer, Rules, Who's That Pokémon, Logout

**Items del menú (no autenticado):** Login, Register

### `PokemonApiService` — API Externa de Pokémon
**Archivo:** `features/whosthatpokemon/services/pokemon-api.service.ts`

| Método | Descripción |
|--------|-------------|
| `getPokemonList(limit)` | GET `https://pokeapi.co/api/v2/pokemon/?limit=802` — Lista de Pokémon |

---

## 8. Interceptores y Guards

### `jwt.interceptor.ts`
Agrega el header `Authorization: Bearer <token>` a todas las peticiones HTTP excepto `/api/auth/login` y `/api/auth/register`.

### `error.interceptor.ts`
Maneja errores HTTP globalmente:
- **0:** Error de conexión
- **400:** Datos inválidos
- **401:** Sesión expirada → logout automático (excepto en requests de auth)
- **403:** Sin permisos
- **404:** Recurso no encontrado
- **500+:** Error del servidor

Usa `SUPPRESS_ERROR_NOTIFICATION` token para suppressar notificaciones en requests específicos.

### `auth.guard.ts`
Guard funcional: Si `StorageService.isAuthenticated()` es `true`, permite el acceso. Si no, redirige a `/`.

---

## 9. Componentes Shared

### `HoloCard` — Carta con Efecto Holográfico
**Archivo:** `shared/components/holo-card/holo-card.ts`

Componente de carta interactivo con efecto 3D y holográfico.

| Input | Tipo | Descripción |
|-------|------|-------------|
| `card` | `any` (requerido) | Datos de la carta |
| `imgSrc` | `string \| null` | URL de la imagen |
| `maxRotation` | `number` (default: 15) | Rotación máxima en grados |
| `rarity` | `string` | Rareza de la carta (determina el patrón holo) |

**Efectos holográficos por rareza:**
- `rainbow`: Arcoíris cónico giratorio
- `secret`: Brillo dorado/plateado
- `vmax`: Brillo dorado/púrpura/rojo
- `ultra`: Brillo dorado/púrpura
- `standard`: Líneas diagonales iridiscentes
- `rare`: Brillo púrpura/cyan
- `uncommon`: Resplandor radial azul
- `common`: Resplandor radial blanco

**Interacción:** Sigue el mouse con `rotateX`/`rotateY`, crea efectos de shine y glare.

### `LazyImageComponent` — Imagen con Carga Diferida
**Archivo:** `shared/components/lazy-image/lazy-image.ts`

| Input | Descripción |
|-------|-------------|
| `src` | URL de imagen de alta resolución |
| `lowResSrc` | URL de imagen de baja resolución |
| `placeholder` | Placeholder personalizado |
| `alt` | Texto alternativo |

Usa `IntersectionObserver` para cargar la imagen alta resolución solo cuando entra en el viewport (margen de 200px).

### `PokeballLoader` — Loader 3D con Three.js
**Archivo:** `shared/components/pokeball-loader/pokeball-loader.ts`

Loader animado que renderiza una Pokébola 3D con Three.js.

| Input | Descripción |
|-------|-------------|
| `mode` | `'overlay'` (pantalla completa) o `'inline'` (en línea) |
| `loading` | Si está cargando |

**Animaciones:**
- Rebote vertical
- Rotación Y constante
- Partículas flotantes (150 partículas)
- Pulso del botón central

### `PokeballHome` — Botón de Inicio
**Archivo:** `shared/components/pokeball-home/pokeball-home.ts`

Botón flotante fijo (arriba-izquierda) que navega al home (`/`). Muestra una Pokébola SVG.

---

## 10. Componente Pokedex (Home)

### `PokedexPage` — Menú Principal
**Archivo:** `features/pokedex/pages/pokedex-page/pokedex-page.ts`

Componente principal que simula un Pokédex 3D con menú lateral y panel de contenido.

**Servicios inyectados:** `GameMenuService`, `TransitionService`, `AudioService`, `StorageService`, `ApiService`, `Router`, `TranslateService`, `NotificationService`

**Funcionalidades:**

| Método | Descripción |
|--------|-------------|
| `onKeydown(event)` | Navegación completa por teclado (flechas, Enter, Escape) |
| `selectItem(index)` | Selecciona un item del menú |
| `activateSelectedItem()` | Activa el item seleccionado |
| `openItem(item)` | Navega a ruta o abre sección |
| `handleJoystick(direction)` | Control por joystick (flechas direccionales) |
| `rotateCamera(direction)` | Cambia ángulo de cámara del Pokédex |
| `powerPress()` | Enciende/apaga el Pokédex con animación |
| `zoomIn()` / `zoomOut()` / `resetZoom()` | Control de zoom |
| `toggleAudio()` | Alterna música de fondo |
| `selectLanguage(code)` | Cambia idioma |
| `cancelWaitingGame()` | Cancela partida en espera |

**Pantallas embebidas:** Profile, Lobby, MatchHistory, DeckSelection, MatchResult, Auth, FriendList

**Sistema de espera de partida:**
- `startWaitingPoll(gameId)` — Polling cada 3s para detectar cuando la partida empieza
- `confirmWaitingDeck()` — Confirma el mazo seleccionado
- `loadWaitingDecks()` — Carga mazos disponibles

---

## 11. Componente Auth

### `Auth` — Login / Registro
**Archivo:** `features/auth/auth.ts`

| Input | Descripción |
|-------|-------------|
| `startTab` | `'login'` o `'register'` (default: `'login'`) |

| Signal | Descripción |
|--------|-------------|
| `username`, `email`, `password`, `confirmPassword` | Campos del formulario |
| `message` | Mensaje de éxito/error |
| `loading` | Estado de carga |
| `success` | Si la operación fue exitosa |

**Validación de contraseña:**
- Mínimo 8 caracteres
- Al menos 1 mayúscula
- Al menos 1 minúscula
- Al menos 1 dígito
- Al menos 1 carácter especial

**Flujo:**
1. Valida campos obligatorios
2. Si es registro: valida email, coincidencia de contraseñas, reglas de contraseña
3. Llama a `AuthService.login()` o `AuthService.register()`
4. En éxito: muestra mensaje, espera 1.2s, llama `menu.logIn()`, abre sección Profile

---

## 12. Componente Profile

### `Profile` — Perfil de Usuario
**Archivo:** `features/profile/profile.ts`

| Signal | Descripción |
|--------|-------------|
| `profile` | Datos del perfil (`ProfileData`) |
| `loading` | Estado de carga |
| `editing` | Modo edición |
| `saving` | Guardando cambios |
| `editForm` | Formulario de edición |

| Método | Descripción |
|--------|-------------|
| `startEdit()` | Activa modo edición con datos actuales |
| `cancelEdit()` | Cancela edición |
| `selectProfilePic(pic)` | Selecciona avatar de la lista predefinida |
| `saveProfile()` | Guarda cambios via `UserService.updateProfile()` |

**Avatares disponibles:** `Fabio.jpg`, `Hernan.jpg`, `Joaco.jpg`, `Ramiro.jpg`, `Santoro.jpg`

---

## 13. Componente Lobby

### `Lobby` — Salas de Espera
**Archivo:** `features/lobby/lobby.ts`

| Signal | Descripción |
|--------|-------------|
| `rooms` | Lista de salas disponibles |
| `loading` | Estado de carga |
| `creating` | Creando partida |
| `importing` | Importando mazo |
| `matchCodeInput` | Input de código de partida |
| `userDecks` | Mazos del usuario |
| `selectedDeckId` | Mazo seleccionado |

| Método | Descripción |
|--------|-------------|
| `loadRooms()` | Carga salas disponibles (con safety timer de 15s) |
| `createGame()` | Crea una nueva sala |
| `joinGame(room)` | Se une a una sala existente |
| `joinByMatchCode()` | Se une por código de partida |
| `importDeckFromCode()` | Importa mazo desde código Base64 |
| `checkAndRejoinActiveGame()` | Verifica si hay partida activa y reconecta |

**Flujo de reconexión:**
1. Al iniciar, verifica `StorageService.activeGameId`
2. Si existe, llama `api.getGame()` para verificar estado
3. Si es `AWAITING_PLAYERS` → abre pantalla de espera
4. Si es `ACTIVE_PLAY` → navega al gameboard
5. Si no, limpia el ID

---

## 14. Componente Deck Builder

### `DeckBuilder` — Constructor de Mazos
**Archivo:** `features/deck-builder/deck-builder.ts`

**Constantes:** `MAX_CARDS = 60`, `MAX_COPIES_PER_CARD = 4`

| Signal | Descripción |
|--------|-------------|
| `allCards` | Todas las cartas disponibles |
| `cardById` | Mapa O(1) de cartas por ID |
| `bySupertype` | Cartas agrupadas por supertipo |
| `decks` | Mazos del usuario |
| `selectedCards` | Cartas seleccionadas para el mazo |
| `deckName` | Nombre del mazo |
| `searchQuery` | Filtro de búsqueda |
| `typeFilter` | Filtro por tipo |
| `stageFilter` | Filtro por etapa |
| `viewedCard` | Carta en vista detallada |

**Validación computed:**
- Total de cartas = 60
- Al menos 1 Pokémon Básico
- Máximo 1 ACE SPEC
- Máximo 4 copias por carta (excepto energía básica)

| Método | Descripción |
|--------|-------------|
| `addCard(card)` | Agrega carta al mazo |
| `removeCard(card)` | Quita carta del mazo |
| `saveDeck()` | Guarda mazo (crea o actualiza) |
| `createNewDeck()` | Limpia el editor |
| `exportDeckCode()` | Exporta mazo a código Base64 |
| `importDeckCode()` | Importa mazo desde código |
| `openCardDetail(card)` | Abre vista detallada de carta |

**Sub-componentes:**
- `CardExplorer` — Explorador de cartas con filtros y paginación
- `DeckRoster` — Lista de cartas del mazo actual
- `ValidationBanner` — Muestra errores de validación

**Audio:** Reproduce sonido de Centro Pokémon en loop al interactuar.

---

## 15. Componente Deck Selection

### `DeckSelection` — Selección de Mazo
**Archivo:** `features/deck-selection/deck-selection.ts`

| Input | Descripción |
|-------|-------------|
| `data` | Objeto con `{ decks: Deck[] }` |

| Método | Descripción |
|--------|-------------|
| `select(id)` | Selecciona/deselecciona un mazo |
| `createNewDeck()` | Navega al Deck Builder |

---

## 16. Componente Card Viewer

### `CardViewer` — Navegador de Cartas
**Archivo:** `features/card-viewer/card-viewer.ts`

Navegador público de todas las cartas del juego con búsqueda, filtros y paginación.

| Signal | Descripción |
|--------|-------------|
| `allCards` | Todas las cartas |
| `bySupertype` | Agrupadas por tipo |
| `searchQuery` | Búsqueda por nombre |
| `typeFilter` | Filtro por tipo (POKEMON/TRAINER/ENERGY) |
| `stageFilter` | Filtro por etapa (BASIC/STAGE_1/STAGE_2) |
| `viewedCard` | Carta en modal de detalle |
| `currentPage` | Página actual |

**Paginación:** 20 cartas por página. Lógica de elipsis para más de 7 páginas.

**Vista detallada:** Muestra imagen holográfica (`HoloCard`), stats, ataques con costos de energía, debilidades, resistencias, rareza.

---

## 17. Componente Friend List

### `FriendList` — Lista de Amigos
**Archivo:** `features/friend-list/friend-list.ts`

| Signal | Descripción |
|--------|-------------|
| `activeTab` | `'friends'` o `'requests'` |
| `friends` | Lista de amigos |
| `requests` | Solicitudes pendientes |
| `searchQuery` | Búsqueda de amigos |
| `showAddFriend` | Modal de agregar amigo |
| `viewingProfile` | Perfil público de un amigo |

| Método | Descripción |
|--------|-------------|
| `sendFriendRequest()` | Envía solicitud de amistad |
| `acceptRequest(id)` | Acepta solicitud |
| `declineRequest(id)` | Rechaza solicitud |
| `removeFriend(id)` | Elimina amigo |
| `viewProfile(userId)` | Ver perfil público |
| `inviteToGame(friend)` | Crea partida y navega a espera |

**Heartbeat:** Envía `heartbeat()` cada 60 segundos para mantener presencia online.

---

## 18. Componente Match History

### `MatchHistory` — Historial de Partidas
**Archivo:** `features/match-history/match-history.ts`

| Input | Descripción |
|-------|-------------|
| `data` | `MatchHistoryData` |

Obtiene historial del usuario via `MatchService.getByPlayerId()`.

---

## 19. Componente Match Result

### `MatchResult` — Resultado de Partida
**Archivo:** `features/match-result/match-result.ts`

| Input | Descripción |
|-------|-------------|
| `data` | `MatchResultData` |

Componente presentacional que muestra el resultado de una partida.

---

## 20. Componente Rulebook

### `Rulebook` — Libro de Reglas
**Archivo:** `features/rulebook/rulebook.ts`

| Signal | Descripción |
|--------|-------------|
| `selectedCategory` | Categoría seleccionada (default: `'basic-rules'`) |
| `expandedIndex` | Sección expandida |

**Sub-componentes (categorías):**

| Componente | Contenido |
|------------|-----------|
| `BasicRulesComponent` | Reglas básicas del juego |
| `GameSetupComponent` | 8 pasos de preparación de partida |
| `CardTypesComponent` | 11 tipos de energía con descripciones |
| `TurnPhasesComponent` | 3 fases del turno (Roba, Acción, Ataca) |
| `BattleDamageComponent` | Reglas de batalla y daño |
| `SpecialConditionsComponent` | 5 condiciones especiales (Envenenado, Quemado, Dormido, Paralizado, Confundido) |
| `FaqComponent` | 9 preguntas frecuentes |

---

## 21. Componente Who's That Pokémon

### `WhosThatPokemon` — Mini-Juego
**Archivo:** `features/whosthatpokemon/whosthatpokemon.ts`

Juego de adivinanza de Pokémon con 10 preguntas.

| Signal | Descripción |
|--------|-------------|
| `pokemon` | Lista de Pokémon (de PokeAPI) |
| `score` | Puntuación actual |
| `question` | Número de pregunta actual |
| `answer` | Pokémon correcto |
| `selected` | Respuesta seleccionada |
| `options` | 4 opciones de respuesta |
| `isPlaying` / `isDone` | Estado del juego |

| Método | Descripción |
|--------|-------------|
| `startGame(val)` | Inicia el juego con N Pokémon |
| `getNextQuestion()` | Genera siguiente pregunta |
| `selectAnswer(name, index)` | Selecciona respuesta |
| `checkAnswer()` | Verifica respuesta (+10 puntos si es correcta) |

**Pipe:** `PrettifyNamePipe` — Convierte nombres como `'nidoran-f'` a `'nidoran♀'`.

---

## 22. Componente Gameboard

### `Gameboard` — Tablero de Juego
**Archivo:** `features/gameboard/gameboard.ts`

Componente principal del juego en tiempo real. El más complejo del proyecto (~756 líneas).

**Servicios inyectados:** `GameWsService`, `ActivatedRoute`, `Router`, `StorageService`, `ApiService`, `AudioService`, `TranslateService`, `DragDropService`

#### Señales de estado del juego

| Signal | Descripción |
|--------|-------------|
| `gameState` | Estado del juego (de WebSocket) |
| `gameOver` | Datos de fin de partida |
| `connected` | Conexión WebSocket activa |
| `myId` | ID del jugador actual |
| `sel` | Selección actual (carta de mano o Pokémon de banca) |
| `energyAttachedThisTurn` | Si ya se adjuntó energía este turno |
| `retreatUsedThisTurn` | Si ya se retiró este turno |
| `supporterPlayedThisTurn` | Si ya se jugó un Partidario este turno |
| `stadiumPlayedThisTurn` | Si ya se jugó un Estadio este turno |

#### Estado optimista

El componente implementa **estado optimista** para que la UI responda inmediatamente antes de confirmación del servidor:

| Signal | Descripción |
|--------|-------------|
| `optRemovedIds` | IDs de cartas removidas de la mano (en vuelo) |
| `optActive` | Override optimista del Pokémon activo |
| `optBench` | Override optimista de la banca (Map<slotIndex, card>) |

Se limpian automáticamente cuando llega un `gameState` confirmado o un error.

#### Computed signals principales

| Signal | Descripción |
|--------|-------------|
| `me` | `PlayerStateDTO` del jugador actual |
| `opponent` | `PlayerStateDTO` del oponente |
| `isMyTurn` | Si es mi turno |
| `phase` | Fase del turno actual |
| `isMain` / `isDraw` | Fase específica |
| `isFinished` | Si la partida terminó |
| `needsPromote` | Si debo promover un Pokémon de banca |
| `myHand` | Mano del jugador (sin optimistic removed) |
| `myActive` | Pokémon activo (con override optimista) |
| `myBenchSlots` | 5 slots de banca (con overrides optimistas) |
| `oppBenchSlots` | 5 slots de banca del oponente |
| `evolvableHandCardIds` | IDs de cartas que pueden evolucionar algo en juego |
| `activeIsTarget` | Si el Pokémon activo es target válido para la selección |

#### Métodos de acción del juego

| Método | Descripción |
|--------|-------------|
| `actStart()` | Inicia la partida |
| `actDraw()` | Roba una carta |
| `actEndTurn()` | Termina el turno |
| `actConcede()` | Se rinde |
| `actAttack(idx)` | Ataca con el ataque idx |
| `actPromoteBench(instanceId)` | Promueve Pokémon de banca |

#### Métodos de interacción con cartas

| Método | Descripción |
|--------|-------------|
| `clickHandCard(card)` | Click en carta de mano → selecciona o juega directamente (items/supporters) |
| `clickActive()` | Click en slot activo → coloca/evoluciona/energía/herramienta/retira |
| `clickBench(idx)` | Click en slot de banca → similar a clickActive pero para banca |
| `clickStadium()` | Juega carta de estadio |
| `clickBoard()` | Deselecciona |

#### Helpers de cartas

| Método | Descripción |
|--------|-------------|
| `img(staticId)` | URL de imagen de la carta |
| `name(id)` | Nombre de la carta |
| `maxHp(id)` / `curHp(c)` / `hpPct(c)` / `hpClass(c)` | Cálculos de HP |
| `kind(staticId)` | Tipo de carta: `'basic'`, `'evolution'`, `'energy'`, `'tool'`, `'item'`, `'supporter'`, `'stadium'` |
| `kindLabel(k)` / `kindClass(k)` | Labels y clases CSS para tipos |
| `statusLabel(s)` | Label abreviado de condiciones (SLP, CNF, PAR, BRN, PSN) |
| `canEvolveOnto(card, target)` | Valida si una carta puede evolucionar sobre otra |
| `canAffordAtk(poke, atk)` | Si el Pokémon tiene suficiente energía para el ataque |

#### Effects (automáticos)

| Effect | Descripción |
|--------|-------------|
| `_clearOpt` | Limpia estado optimista al recibir gameState |
| `_statusPopupEffect` | Muestra popups de nuevas condiciones de estado |
| `_clearOptOnError` | Limpia estado optimista en error del servidor |
| `_gameOverNav` | Navega al home 3s después de game over (con sonido de victoria) |
| `_turnReset` | Resetea flags por turno cuando cambia el jugador activo |
| `_matchCreated` | Reproduce sonido al recibir primer gameState |

---

## 23. Componente Settings

### `Settings` — Configuración
**Archivo:** `features/settings/settings.ts`

| Input | Descripción |
|-------|-------------|
| `data` | `SettingsData` |

Componente presentacional puro. Muestra configuración de audio, gráficos y perfil.

---

## 24. Directivas

### `CardDragDirective` — Arrastre de Cartas
**Archivo:** `features/gameboard/directives/card-drag.directive.ts`

| Selector | `[appCardDrag]` |
|----------|-----------------|

| Input | Descripción |
|-------|-------------|
| `appCardDrag` | `CardDragPayload` (requerido) — Datos de la carta a arrastrar |

| Output | Descripción |
|--------|-------------|
| `cardTap` | Emite cuando se hace tap sin arrastrar |

**Comportamiento:**
- `pointerdown` → Inicia drag en `DragDropService`
- `pointermove` → Si supera umbral (6px), activa clase CSS `dragging`
- `pointerup` → Si no arrastró, emite `cardTap` (click). Si arrastró, limpia clase.
- `pointercancel` → Cancela drag

---

## 25. Pipes

### `PrettifyNamePipe` — Formateo de Nombres
**Archivo:** `features/whosthatpokemon/pipes/prettify-name.pipe.ts`

| Pipe | `prettifyName` |
|------|----------------|

Convierte nombres técnicos de PokéAPI a nombres legibles:
- `'nidoran-f'` → `'nidoran♀'`
- `'mr-mime'` → `'mr. mime'`
- `'type-null'` → `'type: null'`
- `'tapu-koko'` → `'tapu koko'`

---

## 26. Utilidades

### `energyColor()` — Colores de Energía
**Archivo:** `shared/utils/color.utils.ts`

Mapea tipos de energía a colores CSS:
- Fire: `#FF5252`
- Water: `#4FC3F7`
- Grass: `#8BC34A`
- Lightning: `#FFEB3B`
- Psychic: `#E91E63`
- Fighting: `#F44336`
- Darkness: `#607D8B`
- Metal: `#9E9E9E`
- Fairy: `#F48FB1`
- Dragon: `#795548`
- Colorless: `#888`

---

## 27. Mapa de Relaciones

### Servicios → Componentes que los usan

| Servicio | Componentes |
|----------|-------------|
| **ApiService** | PokedexPage, DeckBuilder, CardViewer, Lobby, Gameboard, Hand, PlayerField, OpponentField, StadiumSlot, FriendList |
| **AuthService** | Auth, PokedexPage (via error interceptor) |
| **StorageService** | App, Auth, PokedexPage, DeckBuilder, Lobby, Gameboard, GameWsService, FriendList, MatchHistory |
| **AudioService** | App, PokedexPage, DeckBuilder, CardViewer, Gameboard, TransitionService, NotificationService |
| **GameMenuService** | PokedexPage, Auth, Lobby, FriendList |
| **TransitionService** | PokedexPage, DeckBuilder, CardViewer, DeckSelection |
| **FriendService** | FriendList |
| **UserService** | Profile |
| **MatchService** | MatchHistory |
| **DeckCodeService** | DeckBuilder, Lobby |
| **NotificationService** | PokedexPage, Lobby, Gameboard, error interceptor |
| **GameWsService** | Gameboard, ChatPanel |
| **DragDropService** | Gameboard, Hand, CardDragDirective |
| **CardTooltipService** | Hand, PlayerField, OpponentField, CardTooltip |
| **PokemonApiService** | WhosThatPokemon |

### Diagrama de dependencias principales

```
                    ┌─────────────┐
                    │   App Root   │
                    │ (app.ts)     │
                    └──────┬──────┘
                           │
              ┌────────────┼────────────┐
              │            │            │
     ┌────────▼──────┐ ┌──▼────────┐ ┌─▼──────────────┐
     │ Notification  │ │ Router    │ │ TranslatePipe   │
     │ Component     │ │ Outlet    │ │                 │
     └───────┬───────┘ └─────┬─────┘ └─────────────────┘
             │               │
    ┌────────▼──────┐   ┌───▼──────────────────────────────┐
    │ Notification  │   │                                   │
    │ Service       │   │  PokedexPage (Home)               │
    └───────────────┘   │  ├── GameMenuService              │
                        │  ├── TransitionService            │
                        │  ├── ApiService ────► Backend     │
                        │  ├── AudioService                 │
                        │  ├── StorageService ──► localStorage│
                        │  └── Embebidos:                   │
                        │      ├── Auth ──► AuthService     │
                        │      ├── Profile ──► UserService  │
                        │      ├── Lobby ──► ApiService     │
                        │      ├── DeckSelection            │
                        │      ├── MatchHistory ──► MatchService│
                        │      ├── MatchResult              │
                        │      └── FriendList ──► FriendService│
                        └───────────────────────────────────┘

     ┌───────────────────────────────────────────────────┐
     │  Gameboard (Juego en Tiempo Real)                  │
     │  ├── GameWsService ──► WebSocket (STOMP/SockJS)   │
     │  ├── DragDropService                               │
     │  ├── ApiService                                    │
     │  ├── AudioService                                  │
     │  ├── Sub-componentes:                              │
     │  │   ├── Hand (mano de cartas)                     │
     │  │   ├── PlayerField (campo del jugador)           │
     │  │   ├── OpponentField (campo del oponente)        │
     │  │   ├── ActionPanel (panel de acciones)           │
     │  │   ├── TurnIndicator (indicador de turno)        │
     │  │   ├── ChatPanel (chat en tiempo real)           │
     │  │   ├── CombatLog (log de combate)                │
     │  │   ├── StadiumSlot (slot de estadio)             │
     │  │   ├── CardTooltip (tooltip de cartas)           │
     │  │   ├── AttackAnimation (animación de ataque)     │
     │  │   └── KoAnimation (animación de KO)             │
     │  └── Directive: CardDragDirective                  │
     └───────────────────────────────────────────────────┘
```

### Flujo de datos de una partida

```
1. Lobby → createGame() → POST /api/games
2. Lobby → openGameWaiting(gameId) → PokedexPage embebido
3. Polling cada 3s: GET /api/games/:gameId
4. Cuando phase !== 'AWAITING_PLAYERS' → navega a /gameboard?gameId=X
5. Gameboard.ngOnInit() → GameWsService.connect(gameId, userId)
6. WebSocket conecta → subscribe a topics
7. Backend envía GameStateUpdate → GameWsService.handleEvent()
8. handleEvent() enriquece datos → gameState.set()
9. Gameboard lee gameState() via computed signals
10. Jugador acciona → GameWsService envía comando vía WebSocket
11. Backend procesa → envía nuevo estado → ciclo se repite
```
