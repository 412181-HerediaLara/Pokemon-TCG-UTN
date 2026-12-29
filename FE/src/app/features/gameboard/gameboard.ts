import {
  ChangeDetectionStrategy, Component, computed, inject,
  OnDestroy, OnInit, signal, DestroyRef, effect, untracked
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GameWsService } from './game-ws.service';
import { StorageService } from '../../shared/services/storage.service';
import { ApiService } from '../../shared/services/api.service';
import { AudioService } from '../../shared/services/audio.service';
import type { Card } from '../../shared/models/card.models';
import { ActiveCardDTO, CardState, GamePhase, PlayerStateDTO, TurnPhase } from './gameboard.types';
import { CommonModule, TitleCasePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { DragDropService, CardDragPayload } from './services/drag-drop.service';
import { CardDragDirective } from './directives/card-drag.directive';

type CardKind = 'basic' | 'evolution' | 'energy' | 'tool' | 'item' | 'supporter' | 'stadium';

type Selection =
  | { from: 'hand'; card: ActiveCardDTO; kind: CardKind }
  | { from: 'bench'; benchIdx: number; card: ActiveCardDTO };

@Component({
  selector: 'app-gameboard',
  templateUrl: './gameboard.html',
  styleUrl: './gameboard.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, FormsModule, TitleCasePipe, TranslatePipe, CardDragDirective],
})
export class Gameboard implements OnInit, OnDestroy {
  private readonly ws        = inject(GameWsService);
  private readonly route     = inject(ActivatedRoute);
  private readonly router    = inject(Router);
  private readonly storage   = inject(StorageService);
  private readonly api       = inject(ApiService);
  private readonly audio     = inject(AudioService);
  private readonly translate = inject(TranslateService);
  private readonly destroy   = inject(DestroyRef);
  readonly dnd               = inject(DragDropService);

  readonly gameState   = this.ws.gameState;
  readonly gameOver    = this.ws.gameOver;
  readonly connected   = this.ws.connected;
  readonly wsError     = this.ws.error;
  readonly wsGameError = this.ws.gameError;
  readonly combatLog   = this.ws.combatLog;
  readonly chatMessages = this.ws.chatMessages;

  readonly myId      = signal('');
  readonly chatInput = signal('');
  readonly sel       = signal<Selection | null>(null);
  readonly energyAttachedThisTurn  = signal(false);
  readonly retreatUsedThisTurn     = signal(false);
  readonly supporterPlayedThisTurn = signal(false);
  readonly stadiumPlayedThisTurn   = signal(false);
  readonly shakeActive = signal(false);
  readonly shakeBench  = signal<number | null>(null);
  readonly statusPopups = signal<Map<string, string>>(new Map());
  private prevTurnId: string | null = null;
  private prevStatusMap = new Map<string, CardState[]>();
  private cardMap = new Map<string, Card>();
  private readonly cardMapVersion = signal(0);

  // ── Optimistic state ──────────────────────────────────────────────────────
  // Cards removed from hand optimistically (before server confirms)
  private readonly optRemovedIds = signal<Set<string>>(new Set());
  // Optimistic active pokemon: undefined = no override, null = empty, card = new card
  private readonly optActive     = signal<ActiveCardDTO | null | undefined>(undefined);
  // Optimistic bench placements: slot index → card (null = explicitly empty)
  private readonly optBench      = signal<Map<number, ActiveCardDTO | null>>(new Map());

  // Clear all optimistic state whenever the server sends a confirmed game state
  private readonly _clearOpt = effect(() => {
    this.gameState(); // subscribe to changes
    untracked(() => {
      this.optRemovedIds.set(new Set());
      this.optActive.set(undefined);
      this.optBench.set(new Map());
    });
  });

  // Show floating status popup text when a new condition is applied to any pokemon
  private readonly _statusPopupEffect = effect(() => {
    const state = this.gameState();
    if (!state) return;
    untracked(() => {
      const newPopups = new Map<string, string>();
      const check = (card: ActiveCardDTO | null | undefined) => {
        if (!card) return;
        const prev = this.prevStatusMap.get(card.instanceId) ?? [];
        const added = (card.statusConditions ?? []).filter(s => !prev.includes(s));
        if (added.length > 0) newPopups.set(card.instanceId, added[added.length - 1]);
      };
      Object.values(state.players).forEach(p => {
        check(p.activePokemon);
        p.bench?.forEach(b => check(b));
      });
      if (newPopups.size > 0) {
        this.statusPopups.set(newPopups);
        setTimeout(() => this.statusPopups.set(new Map()), 1500);
      }
      this.prevStatusMap.clear();
      Object.values(state.players).forEach(p => {
        if (p.activePokemon) {
          this.prevStatusMap.set(p.activePokemon.instanceId, [...(p.activePokemon.statusConditions ?? [])]);
        }
        p.bench?.forEach(b => this.prevStatusMap.set(b.instanceId, [...(b.statusConditions ?? [])]));
      });
    });
  });

  // Also clear optimistic state when the server rejects an action
  private readonly _clearOptOnError = effect(() => {
    const err = this.wsGameError();
    untracked(() => {
      if (err) this.audio.play('error');
      this.optRemovedIds.set(new Set());
      this.optActive.set(undefined);
      this.optBench.set(new Map());
      this.sel.set(null);
    });
  });

  // Auto-navigate after game ends to avoid stale board state on re-entry
  private readonly _gameOverNav = effect(() => {
    const over = this.gameOver();
    if (over) {
      untracked(() => {
        if (over.result?.winnerId === this.myId()) {
          this.audio.play('victory');
        }
        this.storage.clearActiveGameId();
        setTimeout(() => {
          this.ws.disconnect();
          this.router.navigate(['/pokedex']);
        }, 3000);
      });
    }
  });

  // Reset per-turn state automatically when turn player changes
  private readonly _turnReset = effect(() => {
    const tid = this.gameState()?.turnPlayerId;
    untracked(() => {
      if (tid && tid !== this.prevTurnId) {
        this.prevTurnId = tid;
        this.audio.play('transition');
        this.energyAttachedThisTurn.set(false);
        this.retreatUsedThisTurn.set(false);
        this.supporterPlayedThisTurn.set(false);
        this.stadiumPlayedThisTurn.set(false);
        this.sel.set(null);
      }
    });
  });

  private gameStartSoundPlayed = false;
  private readonly _matchCreated = effect(() => {
    const state = this.gameState();
    if (state && !this.gameStartSoundPlayed) {
      this.gameStartSoundPlayed = true;
      untracked(() => this.audio.play('match_created'));
    }
  });

  // ── Backend state ─────────────────────────────────────────────────────────
  readonly me = computed<PlayerStateDTO | null>(() => {
    const s = this.gameState();
    return s ? (s.players[this.myId()] ?? null) : null;
  });

  readonly opponent = computed<PlayerStateDTO | null>(() => {
    const s = this.gameState();
    if (!s) return null;
    const id = Object.keys(s.players).find(k => k !== this.myId());
    return id ? s.players[id] : null;
  });

  readonly isMyTurn   = computed(() => this.gameState()?.turnPlayerId === this.myId());
  readonly phase      = computed<TurnPhase>(() => this.gameState()?.turnPhase ?? TurnPhase.DRAW_CARD);
  readonly isMain     = computed(() => this.phase() === TurnPhase.MAIN_ACTION);
  readonly isDraw     = computed(() => this.phase() === TurnPhase.DRAW_CARD);
  readonly isFinished = computed(() => this.gameState()?.phase === GamePhase.FINISHED);

  // True when my active was KO'd and I must promote a bench pokemon
  readonly needsPromote = computed(() =>
    this.gameState()?.phase === GamePhase.ACTIVE_PLAY
    && !this.isMyTurn()
    && !this.myActive()
    && this.myBenchSlots().some(p => p !== null)
  );

  readonly isSuddenDeath = computed(() =>
    this.gameState()?.phase === GamePhase.SUDDEN_DEATH
  );

  // ── Display state (backend + optimistic merged) ────────────────────────────
  /** Hand cards minus any that are in-flight to a target */
  readonly myHand = computed(() => {
    const removed = this.optRemovedIds();
    return (this.me()?.hand ?? []).filter(c => !removed.has(c.instanceId));
  });

  /** Active pokemon with optimistic override */
  readonly myActive = computed<ActiveCardDTO | null>(() => {
    const opt = this.optActive();
    return opt !== undefined ? opt : (this.me()?.activePokemon ?? null);
  });

  /** My bench (5 slots) with optimistic overrides */
  readonly myBenchSlots = computed<(ActiveCardDTO | null)[]>(() => {
    const backend = this.me()?.bench ?? [];
    const optMap  = this.optBench();
    return Array.from({ length: 5 }, (_, i) =>
      optMap.has(i) ? (optMap.get(i) ?? null) : (backend[i] ?? null)
    );
  });

  /** Opponent bench (5 slots, no optimistic) */
  readonly oppBenchSlots = computed<(ActiveCardDTO | null)[]>(() => {
    const b = this.opponent()?.bench ?? [];
    return Array.from({ length: 5 }, (_, i) => b[i] ?? null);
  });

  /** instanceIds of hand cards that can evolve a Pokémon currently in play */
  readonly evolvableHandCardIds = computed<Set<string>>(() => {
    this.cardMapVersion();
    const hand   = this.myHand();
    const active = this.myActive();
    const bench  = this.myBenchSlots();

    const boardNames = new Set<string>();
    if (active) {
      const c = this.cardMap.get(active.staticCardId);
      if (c) boardNames.add(c.name.toLowerCase());
    }
    for (const p of bench) {
      if (p) {
        const c = this.cardMap.get(p.staticCardId);
        if (c) boardNames.add(c.name.toLowerCase());
      }
    }

    const result = new Set<string>();
    for (const hc of hand) {
      const c = this.cardMap.get(hc.staticCardId);
      if (c?.evolvesFrom && boardNames.has(c.evolvesFrom.toLowerCase())) {
        result.add(hc.instanceId);
      }
    }
    return result;
  });

  // ── Target checks ─────────────────────────────────────────────────────────
  readonly activeIsTarget = computed(() => {
    const s = this.sel();
    if (!s || !this.isMyTurn() || !this.isMain()) return false;
    if (s.from === 'bench') return !this.retreatUsedThisTurn();
    const k = s.kind;
    if (k === 'basic')  return !this.myActive();
    if (k === 'energy') return !!this.myActive() && !this.energyAttachedThisTurn();
    if (k === 'tool')   return !!this.myActive();
    if (k === 'evolution') {
      const active = this.myActive();
      if (!active) return false;
      const evoCard = this.cardMap.get(s.card.staticCardId);
      const tgtCard = this.cardMap.get(active.staticCardId);
      return !!(evoCard && tgtCard && this.canEvolveOnto(evoCard, tgtCard));
    }
    return false;
  });

  benchIsTarget(idx: number): boolean {
    const s = this.sel();
    if (!s || !this.isMyTurn() || !this.isMain()) return false;
    if (s.from === 'bench') return false;
    const pokemon = this.myBenchSlots()[idx];
    switch (s.kind) {
      case 'basic':     return !pokemon;
      case 'energy':    return !!pokemon && !this.energyAttachedThisTurn();
      case 'tool':      return !!pokemon;
      case 'evolution': {
        if (!pokemon) return false;
        const evoCard = this.cardMap.get(s.card.staticCardId);
        const tgtCard = this.cardMap.get(pokemon.staticCardId);
        return !!(evoCard && tgtCard && this.canEvolveOnto(evoCard, tgtCard));
      }
      default:          return false;
    }
  }

  // ── Lifecycle ─────────────────────────────────────────────────────────────
  ngOnInit(): void {
    const id = this.storage.userId();
    this.myId.set(id);
    this.api.getAllCardsMapped()
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe(cards => {
        for (const c of cards) this.cardMap.set(c.id, c);
        this.cardMapVersion.update(v => v + 1);
      });
    this.route.queryParams
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe(p => this.ws.connect(p['gameId'] ?? '', id));
    this.dnd.drops$
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe(({ zone, payload }) => this.handleDrop(zone, payload));
  }

  ngOnDestroy(): void { this.ws.disconnect(); }

  // ── Card helpers ──────────────────────────────────────────────────────────
  img(staticId: string): string {
    const c = this.cardMap.get(staticId);
    if (c?.imageSmall) return c.imageSmall;
    const i = staticId.lastIndexOf('-');
    if (i === -1) return 'assets/card-back.png';
    return `https://images.pokemontcg.io/${staticId.slice(0, i)}/${staticId.slice(i + 1)}.png`;
  }

  name(id: string): string     { return this.cardMap.get(id)?.name ?? id; }
  maxHp(id: string): number    { return this.cardMap.get(id)?.hp ?? 0; }
  retreatC(id: string): number { return this.cardMap.get(id)?.retreatCost ?? 0; }
  attacks(id: string)          { return this.cardMap.get(id)?.attacks ?? []; }

  curHp(c: ActiveCardDTO): number {
    return Math.max(0, this.maxHp(c.staticCardId) - c.damageCounters * 10);
  }
  hpPct(c: ActiveCardDTO): number {
    const m = this.maxHp(c.staticCardId);
    return m ? Math.max(0, Math.min(100, this.curHp(c) / m * 100)) : 100;
  }
  hpClass(c: ActiveCardDTO): string {
    const p = this.hpPct(c);
    return p > 50 ? 'hp-ok' : p > 25 ? 'hp-warn' : 'hp-crit';
  }

  kind(staticId: string): CardKind {
    const c = this.cardMap.get(staticId);
    if (!c) return 'item';
    const supertype = c.supertype?.toUpperCase();
    if (supertype === 'POKEMON')
      return (!c.stage || c.stage === 'Basic' || c.stage === 'BASIC') ? 'basic' : 'evolution';
    if (supertype === 'ENERGY') return 'energy';
    if (supertype === 'TRAINER') {
      const et = c.effectType?.toUpperCase();
      if (et === 'TOOL')      return 'tool';
      if (et === 'SUPPORTER') return 'supporter';
      if (et === 'STADIUM')   return 'stadium';
      return 'item';
    }
    return 'item';
  }

  kindLabel(k: CardKind): string {
    return ({ basic: 'B', evolution: 'Ev', energy: '⚡', tool: '⚙', item: 'I', supporter: 'S', stadium: '🏟' } as Record<string, string>)[k] ?? '?';
  }
  kindClass(k: CardKind): string {
    return ({ basic: 'b-basic', evolution: 'b-evo', energy: 'b-energy', tool: 'b-tool', item: 'b-trainer', supporter: 'b-supporter', stadium: 'b-stadium' } as Record<string, string>)[k] ?? '';
  }

  statusLabel(s: CardState): string {
    return ({ ASLEEP: 'SLP', CONFUSED: 'CNF', PARALYZED: 'PAR', BURNED: 'BRN', POISONED: 'PSN' } as Record<string, string>)[s] ?? s;
  }

  range(n: number): number[] { return Array.from({ length: Math.max(0, n) }, (_, i) => i); }

  dragPayload(card: ActiveCardDTO): CardDragPayload {
    const k = this.kind(card.staticCardId);
    const type: CardDragPayload['type'] =
      (k === 'basic' || k === 'evolution' || k === 'energy' || k === 'tool') ? k : 'trainer';
    return { instanceId: card.instanceId, staticCardId: card.staticCardId, type };
  }

  // ── Evolution validation ───────────────────────────────────────────────────
  canEvolveOnto(cardToPlay: Card, targetCard: Card): boolean {
    if (!cardToPlay.evolvesFrom) return false;
    return cardToPlay.evolvesFrom.toLowerCase() === targetCard.name.toLowerCase();
  }

  private triggerShakeActive(): void {
    this.shakeActive.set(true);
    setTimeout(() => this.shakeActive.set(false), 500);
  }

  private triggerShakeBench(idx: number): void {
    this.shakeBench.set(idx);
    setTimeout(() => this.shakeBench.set(null), 500);
  }

  // ── Click: hand card ──────────────────────────────────────────────────────
  clickHandCard(card: ActiveCardDTO): void {
    if (!this.isMyTurn() || !this.isMain()) return;
    const k = this.kind(card.staticCardId);

    if (k === 'item') {
      this.audio.play('card_play');
      this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
      this.ws.playCard(card.instanceId, 'TRAINER');
      return;
    }

    if (k === 'supporter') {
      if (this.supporterPlayedThisTurn()) return;
      this.audio.play('card_play');
      this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
      this.ws.playCard(card.instanceId, 'TRAINER');
      this.supporterPlayedThisTurn.set(true);
      return;
    }

    // stadium / basic / evolution / energy / tool → select for placement
    if (k === 'stadium' && this.stadiumPlayedThisTurn()) return;

    const cur = this.sel();
    if (cur?.from === 'hand' && cur.card.instanceId === card.instanceId) {
      this.sel.set(null); // toggle off
      return;
    }
    this.sel.set({ from: 'hand', card, kind: k });
  }

  // ── Click: active slot ────────────────────────────────────────────────────
  clickActive(): void {
    const s = this.sel();
    if (!s || !this.isMyTurn() || !this.isMain()) return;

    const curActive = this.myActive();

    if (s.from === 'bench') {
      if (this.retreatUsedThisTurn()) return;
      const benchCard = s.card;
      const benchIdx  = s.benchIdx;
      this.optActive.set({ ...benchCard });
      this.optBench.update(m => {
        const nm = new Map(m);
        nm.set(benchIdx, curActive);
        return nm;
      });
      this.ws.retreat(benchCard.instanceId);
      this.retreatUsedThisTurn.set(true);
      this.sel.set(null);
      return;
    }

    const card = s.card;
    switch (s.kind) {
      case 'basic':
        if (!curActive) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optActive.set({ ...card });
          this.ws.playCard(card.instanceId, 'PLAY_BASIC');
          this.sel.set(null);
        }
        break;
      case 'energy':
        if (curActive && !this.energyAttachedThisTurn()) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optActive.set({ ...curActive, attachedEnergyCount: curActive.attachedEnergyCount + 1 });
          this.ws.playCard(card.instanceId, 'ATTACH_ENERGY', curActive.instanceId);
          this.energyAttachedThisTurn.set(true);
          this.sel.set(null);
        }
        break;
      case 'evolution':
        if (curActive) {
          const evoCard = this.cardMap.get(card.staticCardId);
          const tgtCard = this.cardMap.get(curActive.staticCardId);
          if (!evoCard || !tgtCard || !this.canEvolveOnto(evoCard, tgtCard)) {
            this.triggerShakeActive();
            this.sel.set(null);
            return;
          }
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optActive.set({
            ...card,
            damageCounters: curActive.damageCounters,
            attachedEnergyCount: curActive.attachedEnergyCount,
            statusConditions: curActive.statusConditions,
          });
          this.ws.playCard(card.instanceId, 'EVOLVE', curActive.instanceId);
          this.sel.set(null);
        }
        break;
      case 'tool':
        if (curActive) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optActive.set({ ...curActive, attachedToolId: card.instanceId });
          this.ws.playCard(card.instanceId, 'ATTACH_TOOL', curActive.instanceId);
          this.sel.set(null);
        }
        break;
    }
  }

  // ── Click: bench slot ─────────────────────────────────────────────────────
  clickBench(idx: number): void {
    const s       = this.sel();
    const pokemon = this.myBenchSlots()[idx];

    if (!s) {
      // Nothing selected: select bench pokemon for retreat
      if (pokemon && this.isMyTurn() && this.isMain()) {
        this.sel.set({ from: 'bench', benchIdx: idx, card: pokemon });
      }
      return;
    }

    if (s.from === 'bench') {
      // Change selection to another bench pokemon, or deselect
      if (pokemon && idx !== s.benchIdx) {
        this.sel.set({ from: 'bench', benchIdx: idx, card: pokemon });
      } else if (idx === s.benchIdx) {
        this.sel.set(null);
      }
      return;
    }

    if (!this.isMyTurn() || !this.isMain()) return;
    const card = s.card;

    switch (s.kind) {
      case 'basic':
        if (!pokemon) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optBench.update(m => { const nm = new Map(m); nm.set(idx, { ...card }); return nm; });
          this.ws.playCard(card.instanceId, 'PLAY_BASIC', String(idx));
          this.sel.set(null);
        }
        break;
      case 'energy':
        if (pokemon && !this.energyAttachedThisTurn()) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optBench.update(m => {
            const nm = new Map(m);
            nm.set(idx, { ...pokemon, attachedEnergyCount: pokemon.attachedEnergyCount + 1 });
            return nm;
          });
          this.ws.playCard(card.instanceId, 'ATTACH_ENERGY', pokemon.instanceId);
          this.energyAttachedThisTurn.set(true);
          this.sel.set(null);
        }
        break;
      case 'evolution':
        if (pokemon) {
          const evoCard = this.cardMap.get(card.staticCardId);
          const tgtCard = this.cardMap.get(pokemon.staticCardId);
          if (!evoCard || !tgtCard || !this.canEvolveOnto(evoCard, tgtCard)) {
            this.triggerShakeBench(idx);
            this.sel.set(null);
            return;
          }
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optBench.update(m => {
            const nm = new Map(m);
            nm.set(idx, {
              ...card,
              damageCounters: pokemon.damageCounters,
              attachedEnergyCount: pokemon.attachedEnergyCount,
              statusConditions: pokemon.statusConditions,
            });
            return nm;
          });
          this.ws.playCard(card.instanceId, 'EVOLVE', pokemon.instanceId);
          this.sel.set(null);
        }
        break;
      case 'tool':
        if (pokemon) {
          this.optRemovedIds.update(set => new Set([...set, card.instanceId]));
          this.optBench.update(m => {
            const nm = new Map(m);
            nm.set(idx, { ...pokemon, attachedToolId: card.instanceId });
            return nm;
          });
          this.ws.playCard(card.instanceId, 'ATTACH_TOOL', pokemon.instanceId);
          this.sel.set(null);
        }
        break;
    }
  }

  // ── Click: stadium ────────────────────────────────────────────────────────
  clickStadium(): void {
    const s = this.sel();
    if (!s || s.from !== 'hand' || s.kind !== 'stadium') return;
    if (this.stadiumPlayedThisTurn()) return;
    this.optRemovedIds.update(set => new Set([...set, s.card.instanceId]));
    this.ws.playCard(s.card.instanceId, 'TRAINER');
    this.stadiumPlayedThisTurn.set(true);
    this.sel.set(null);
  }

  /** Deselect when clicking empty board area */
  clickBoard(): void { this.sel.set(null); }

  // ── Drag & drop result ────────────────────────────────────────────────────
  private handleDrop(zone: string, payload: CardDragPayload): void {
    if (!this.isMyTurn() || !this.isMain()) return;
    const card = this.myHand().find(c => c.instanceId === payload.instanceId);
    if (!card) return;
    const k = this.kind(card.staticCardId);

    if (zone === 'ACTIVE') {
      const curActive = this.myActive();
      switch (k) {
        case 'basic':
          if (!curActive) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optActive.set({ ...card });
            this.ws.playCard(card.instanceId, 'PLAY_BASIC');
          }
          break;
        case 'energy':
          if (curActive && !this.energyAttachedThisTurn()) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optActive.set({ ...curActive, attachedEnergyCount: curActive.attachedEnergyCount + 1 });
            this.ws.playCard(card.instanceId, 'ATTACH_ENERGY', curActive.instanceId);
            this.energyAttachedThisTurn.set(true);
          }
          break;
        case 'evolution':
          if (curActive) {
            const evoCard = this.cardMap.get(card.staticCardId);
            const tgtCard = this.cardMap.get(curActive.staticCardId);
            if (!evoCard || !tgtCard || !this.canEvolveOnto(evoCard, tgtCard)) { this.triggerShakeActive(); return; }
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optActive.set({ ...card, damageCounters: curActive.damageCounters, attachedEnergyCount: curActive.attachedEnergyCount, statusConditions: curActive.statusConditions });
            this.ws.playCard(card.instanceId, 'EVOLVE', curActive.instanceId);
          }
          break;
        case 'tool':
          if (curActive) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optActive.set({ ...curActive, attachedToolId: card.instanceId });
            this.ws.playCard(card.instanceId, 'ATTACH_TOOL', curActive.instanceId);
          }
          break;
      }
    } else if (zone.startsWith('BENCH_')) {
      const idx     = parseInt(zone.slice(6), 10);
      const pokemon = this.myBenchSlots()[idx];
      switch (k) {
        case 'basic':
          if (!pokemon) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optBench.update(m => { const nm = new Map(m); nm.set(idx, { ...card }); return nm; });
            this.ws.playCard(card.instanceId, 'PLAY_BASIC', String(idx));
          }
          break;
        case 'energy':
          if (pokemon && !this.energyAttachedThisTurn()) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optBench.update(m => { const nm = new Map(m); nm.set(idx, { ...pokemon, attachedEnergyCount: pokemon.attachedEnergyCount + 1 }); return nm; });
            this.ws.playCard(card.instanceId, 'ATTACH_ENERGY', pokemon.instanceId);
            this.energyAttachedThisTurn.set(true);
          }
          break;
        case 'evolution':
          if (pokemon) {
            const evoCard = this.cardMap.get(card.staticCardId);
            const tgtCard = this.cardMap.get(pokemon.staticCardId);
            if (!evoCard || !tgtCard || !this.canEvolveOnto(evoCard, tgtCard)) { this.triggerShakeBench(idx); return; }
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optBench.update(m => { const nm = new Map(m); nm.set(idx, { ...card, damageCounters: pokemon.damageCounters, attachedEnergyCount: pokemon.attachedEnergyCount, statusConditions: pokemon.statusConditions }); return nm; });
            this.ws.playCard(card.instanceId, 'EVOLVE', pokemon.instanceId);
          }
          break;
        case 'tool':
          if (pokemon) {
            this.optRemovedIds.update(s => new Set([...s, card.instanceId]));
            this.optBench.update(m => { const nm = new Map(m); nm.set(idx, { ...pokemon, attachedToolId: card.instanceId }); return nm; });
            this.ws.playCard(card.instanceId, 'ATTACH_TOOL', pokemon.instanceId);
          }
          break;
      }
    }
  }

  // ── Game actions ──────────────────────────────────────────────────────────
  actStart()   { this.ws.startGame(); }
  actDraw()    { this.audio.play('draw'); this.ws.drawCard(); }
  actEndTurn() {
    if (!this.isMyTurn() || !this.isMain()) return;
    if (!this.myActive()) return;
    this.ws.endTurn();
    this.sel.set(null);
  }
  actConcede() { if (confirm('¿Rendirse?')) this.ws.concede(); }

  actPromoteBench(instanceId: string): void {
    if (!this.needsPromote()) return;
    this.ws.promoteBench(instanceId);
  }

  dismissError(): void {
    this.ws.gameError.set(null);
  }

  atkCost(atk: { cost?: string[] }): number {
    return atk.cost?.length ?? 0;
  }

  canAffordAtk(poke: { attachedEnergyCount: number }, atk: { cost?: string[] }): boolean {
    return poke.attachedEnergyCount >= this.atkCost(atk);
  }

  actAttack(idx: number): void {
    if (!this.isMyTurn() || !this.isMain()) return;
    this.audio.play('attack');
    this.ws.attack(idx);
  }

  // ── Safe template accessors for discriminated union ───────────────────────
  selKind(): CardKind | null {
    const s = this.sel();
    return s?.from === 'hand' ? s.kind : null;
  }

  selBenchIdx(): number | null {
    const s = this.sel();
    return s?.from === 'bench' ? s.benchIdx : null;
  }

  // ── Chat ──────────────────────────────────────────────────────────────────
  sendChat(): void {
    const msg = this.chatInput().trim();
    if (!msg) return;
    this.ws.sendChat(msg, this.storage.username() || this.myId());
    this.chatInput.set('');
  }

  chatLineSender(line: string): string {
    const i = line.indexOf(': ');
    return i >= 0 ? line.slice(0, i) : '';
  }

  chatLineBody(line: string): string {
    const i = line.indexOf(': ');
    return i >= 0 ? line.slice(i + 2) : line;
  }

  isMyChatLine(line: string): boolean {
    const myName = this.storage.username() || this.myId();
    return this.chatLineSender(line) === myName;
  }

  atkCostClass(e: string): string { return 'ecost ecost-' + e.toLowerCase(); }

  atkBtnTitle(poke: { attachedEnergyCount: number }, atk: { name: string; cost?: string[] }): string {
    if (this.canAffordAtk(poke, atk)) return atk.name;
    return this.translate.instant('gameboard.insufficientEnergy', { cost: this.atkCost(atk) });
  }
}
