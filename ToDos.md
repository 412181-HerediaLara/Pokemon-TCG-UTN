# Todos — Pokémon TCG Clone

## Scope: XY1-only

Backend already syncs only XY1 from pokemontcg.io (`CardSyncService.SET_FILTER = "set.id:xy1"`).
Frontend must be aligned to request and use only XY1 cards.

## To do — XY1-only catalog alignment
- [ ] **Align seed data to XY1**
  - Either update `data.sql` to use XY1 card IDs, or remove card inserts from `data.sql` and rely on `SeedDataLoader` / `CardSyncService`.
- [ ] **Add backend XY1-only filter or endpoint**
  - Add a repository method `/api/cards/set/xy1` or filter `/api/cards` to return only cards whose ID starts with `xy1-`.
- [ ] **Change FE `getAllCards()` page size**
  - Replace `size=23000` with `size=500` (XY1 has ~146 cards).

---

# Gameboard — Architecture & Features

## Components Map

| Component | Role | Status |
|-----------|------|--------|
| `Gameboard` (root) | Orchestrator. Owns computed state, routes all actions to WS service | Working |
| `OpponentField` | Read-only opponent display: active + bench + piles | Working |
| `PlayerField` | Player's field: active slot + 5 bench slots + piles. CDK drag-drop + click-to-place | Fixed |
| `Hand` | Player's hand. CDK drag source + click-select | Fixed |
| `ActionPanel` | Buttons: Draw, Evolve, Energy, Trainer, Retreat, Attack, End Turn | Working |
| `StadiumSlot` | CDK drop target for stadium trainer cards | Working |
| `TurnIndicator` | Whose turn, phase, timer | Working |
| `CombatLog` | Scrollable combat history | Working |
| `AttackAnimation` | Damage number overlay | Working |
| `KoAnimation` | KO flash overlay | Working |
| `CardTooltip` | Floating card detail on hover | Working |
| `ChatPanel` | In-game chat | Working |

## Services

| Service | Role |
|---------|------|
| `GameWsService` | Central state owner. STOMP, sends actions, enriches cards with HP |
| `TargetHighlightService` | Drag/click state, valid/invalid highlights per slot |
| `DropListRegistryService` | Signal-based CdkDropList registry for cross-list drag-drop |
| `CardTooltipService` | Tooltip position/content |

## Game Flow (FSM)

```
AWAITING_PLAYERS → SETUP → ACTIVE_PLAY
                                ↓
                    ┌─── DRAW_CARD ←──────────────────┐
                    ↓                                  │
               MAIN_ACTION ──→ ATTACK_EXECUTION ──→ BETWEEN_TURNS
                    │                                  │
                    └── (end turn without attack) ─────┘
                                                        ↓
                                                   FINISHED
```

## TurnPhase Behaviors

| Phase | Player Can Do |
|-------|---------------|
| `DRAW_CARD` | Auto-draw 1 card. If deck empty → auto-loss. |
| `MAIN_ACTION` | Place basic to bench, attach energy (1/turn), evolve, play trainer/tool, retreat, declare attack, end turn |
| `ATTACK_EXECUTION` | Attack resolves server-side. Damage applied. KO check. |
| `BETWEEN_TURNS` | Status effects process. Turn yields to opponent. |

---

# Gameboard — Detailed Feature Plan

## 1. Card Placement (Hand → Field)

### 1.1 Drag-and-Drop
- **Mechanic**: CDK drag from hand, drop on active/bench slot
- **Validation**: Server-side via `MoveValidator`. Client-side via `isDropValid()` (basic→empty slot, energy/evolution/tool→occupied slot)
- **Optimistic update**: `transferArrayItem` moves card locally. Server response overwrites.
- **Status**: FIXED

### 1.2 Click-to-Place
- **Mechanic**: Click card in hand → highlights valid slots → click target slot
- **Validation**: `TargetHighlightService.activeHighlight()` / `benchHighlights()` computed signals
- **Status**: FIXED

### 1.3 Card Types & Placement Rules
| Card Type | Target | Rule |
|-----------|--------|------|
| Basic Pokémon | Empty bench slot | Max 5 bench. During setup: also empty active slot |
| Energy | Active or bench Pokémon | 1 energy per turn max |
| Evolution | Pokémon matching `evolvesFrom` name | Stage chain must be valid |
| Tool | Active or bench Pokémon (no existing tool) | 1 tool per Pokémon |
| Trainer (Item) | Immediate effect, no target | Card goes to discard |
| Trainer (Stadium) | Stadium slot | Replaces previous stadium |
| Trainer (Supporter) | Immediate effect | 1 per turn max |

## 2. Combat System

### 2.1 Attack Declaration
- **Prerequisite**: Active Pokémon must exist, have attached energy ≥ attack cost
- **Flow**: Click "Attack 1" or "Attack 2" → `ATTACK_EXECUTION` phase → server resolves
- **Status**: Working

### 2.2 Damage Calculation (BE)
- Base damage from attack definition
- Weakness/resistance multipliers
- Trainer card modifiers
- Applied to opponent's active `damageCounters`

### 2.3 KO Resolution (BE)
- If HP ≤ 0 → Pokémon discarded
- Auto-promote first bench Pokémon to active
- If bench empty → `BENCH_OUT` victory
- If all prizes taken → `PRIZE_OUT` victory

### 2.4 Status Conditions
| Condition | Effect (end of turn) |
|-----------|---------------------|
| POISONED | +10 damage |
| BURNED | +20 damage |
| CONFUSED | 50% attack fail |
| ASLEEP | Flip to wake or stay |
| PARALYZED | Cannot act |

- **Visual**: Card rotation (Asleep=90°, Confused=180°, Paralyzed=270°) + icon overlays
- **Status**: BE handles effects. FE renders via `statusConditions` array

## 3. Retreat System
- **Mechanic**: Select bench Pokémon from dropdown → click "Retreat"
- **Cost**: `retreatCost` colorless energy paid from active's `attachedEnergyCount`
- **Swap**: Active ↔ bench positions
- **Status**: Working

## 4. Energy System
- **Rule**: 1 energy attachment per turn, from hand to any Pokémon on field
- **Tracking**: `energyAttachedThisTurn` signal in gameboard
- **Visual**: Energy dots below Pokémon card
- **Status**: Working

## 5. Evolution System
- **Rule**: Play evolution card from hand onto matching bench/active Pokémon
- **Validation**: Server checks `evolvesFrom` name matches
- **Retains**: Damage counters and attached energy carry over
- **Status**: Working

## 6. Trainer Cards
- **Types**: ITEM, SUPPORTER, STADIUM
- **ITEM**: Immediate effect, card → discard
- **SUPPORTER**: 1 per turn, immediate effect
- **STADIUM**: Placed in stadium slot, replaces previous
- **Status**: Working

## 7. Game Over
- **Triggers**: `PRIZE_OUT`, `BENCH_OUT`, `DECK_OUT`, `TIMEOUT`, `CONCEDE`
- **Overlay**: Shows result text + victory type
- **Status**: Working (basic overlay)

---

# Gameboard — Bug Fixes & Hardening

## Recently Fixed
- [x] **Drag-drop bounce-back** — `endDrag()` was clearing `_activeCard`, triggering signal cascade that replaced CDK data arrays during drop animation
- [x] **Click-to-place broken** — CDK's `dragStart`/`dragEnd` on pointer events was wiping `_activeCard` set by `toggleClickSelect`
- [x] **Deferred cleanup** — `clearActive()` now called in `_pendingClearEffect` (on hand change) and phase-change effect

## Still To Fix

### Critical
- [ ] **Harden `GameWsService.connect()`** — prevent multiple STOMP clients / reconnection storms by adding an `isConnecting` guard, validating `gameId`, and disconnecting safely before reconnecting.
- [ ] **Fix lobby → gameboard flow** — after `createGame()` succeeds, navigate to the pokedex waiting page (or directly to `/gameboard`) and start waiting-game polling.
- [ ] **Fix waiting-game polling leaks** — use RxJS `interval` + `switchMap` + cleanup instead of raw `setInterval` and nested subscriptions.
- [ ] **Clear gameboard animation `setTimeout`s** in `ngOnDestroy`. Currently `attackAnimTimer` and `koAnimTimer` are cleared, but other component timeouts may leak.

### Medium
- [ ] **Add `takeUntilDestroyed()` to all loose subscriptions** in:
  - `lobby.ts` (`loadRooms`, `loadDecks`)
  - `hand.ts`
  - `gameboard.ts` (if needed)
- [ ] **Ensure unique CDK drop-list IDs** to avoid drag-drop registry churn. Each bench/active slot must have a unique `id` attribute on its `cdkDropList`.
- [ ] **Fix `Lobby.importDeckFromCode()`** to call `loadDecks()` instead of `loadRooms()`.
- [ ] **Improve game-over overlay** — show victory type, match result details, play-again button, return-to-lobby button.
- [ ] **Add concede confirmation dialog** — currently `handleConcede()` sends immediately without confirmation.

### Low
- [ ] **Combat log auto-scroll** — ensure smooth scroll-to-bottom on new entries
- [ ] **Card tooltip positioning** — prevent overflow off-screen edges
- [ ] **Responsive layout** — gameboard should work on tablet (768px+)
- [ ] **Accessibility** — keyboard navigation for hand cards, ARIA labels on slots

---

# Gameboard — Future Features (Post-MVP)

## Not Yet Implemented
- [ ] **Ability activation** — BE has stub, FE shows "not yet implemented" notification
- [ ] **Card draw animation** — visual card flying from deck to hand
- [ ] **Attack animation enhancement** — currently only damage number, could add card shake/flash
- [ ] **Prize card reveal** — show when prize is taken
- [ ] **Deck counter warning** — alert when deck is low (< 5 cards)
- [ ] **Turn timer warning** — visual countdown when < 30s remaining
- [ ] **Spectator mode** — watch ongoing games
- [ ] **Game history / replays** — review past games

---

# Blocked / Needs Verification
- [ ] `GameIntegrationTest` hangs when run with full suite — investigate context startup.
- [ ] Confirm browser console error during lobby → gameboard crash.
