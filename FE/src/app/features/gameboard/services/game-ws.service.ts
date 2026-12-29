import { Injectable, inject, signal, OnDestroy } from '@angular/core';
import { Client, IMessage, IFrame, StompSubscription } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { StorageService } from '../../../shared/services/storage.service';
import { ApiService } from '../../../shared/services/api.service';
import { NotificationService } from '../../../core/services/notification.service';
import type { ChatMessage, CombatLogEntry, GameStateDTO, ActiveCardDTO, GameEventMessage, GameOverPayload } from '../types/gameboard.types';

@Injectable({ providedIn: 'root' })
export class GameWsService implements OnDestroy {
  private readonly storage = inject(StorageService);
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);

  private client: Client | null = null;
  private cardHpCache = new Map<string, number>();
  private userSub: StompSubscription | null = null;
  private topicSub: StompSubscription | null = null;
  private chatSub: StompSubscription | null = null;
  private currentGameId = '';
  private isConnecting = false;
  private connectionGeneration = 0;

  readonly gameState = signal<GameStateDTO | null>(null);
  readonly isConnected = signal(false);
  readonly gameOver = signal<GameOverPayload | null>(null);
  readonly chatMessages = signal<ChatMessage[]>([]);
  readonly combatLog = signal<CombatLogEntry[]>([]);

  private logIdCounter = 0;

  constructor() {
    this.api.getAllCards().subscribe({
      next: (cards) => {
        for (const card of cards) {
          if (card.hp != null) {
            this.cardHpCache.set(card.id, card.hp);
          }
        }
      },
      error: () => console.warn('[WS] Failed to load card HP cache'),
    });
  }

  connect(gameId: string, playerId: string): void {
    if (!gameId) {
      console.error('[WS] Cannot connect — gameId is required');
      return;
    }

    if (this.isConnecting) {
      console.warn('[WS] Connection already in progress, skipping');
      return;
    }

    this.disconnect();

    const gen = ++this.connectionGeneration;
    this.isConnecting = true;
    this.currentGameId = gameId;

    this.client = new Client({
      webSocketFactory: () => new SockJS('/game-ws'),
      connectHeaders: {
        Authorization: `Bearer ${this.storage.getAccessToken() ?? ''}`,
      },
      reconnectDelay: 3000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,

      onConnect: () => {
        if (gen !== this.connectionGeneration) return;
        this.isConnecting = false;
        this.isConnected.set(true);
        this.subscribeToQueue();
        this.subscribeToTopic(gameId);
        this.subscribeToChat(gameId);
        this.joinGame(gameId, playerId);
      },

      onDisconnect: () => {
        if (gen !== this.connectionGeneration) return;
        this.isConnecting = false;
        this.isConnected.set(false);
      },

      onStompError: (frame: IFrame) => {
        if (gen !== this.connectionGeneration) return;
        this.isConnecting = false;
        console.error('[WS] STOMP error:', frame.headers['message']);
        this.isConnected.set(false);
        this.client?.deactivate();
      },

      onWebSocketClose: () => {
        if (gen !== this.connectionGeneration) return;
        this.isConnecting = false;
        this.isConnected.set(false);
      },
    });

    this.client.activate();
  }

  disconnect(): void {
    this.userSub?.unsubscribe();
    this.topicSub?.unsubscribe();
    this.chatSub?.unsubscribe();
    this.userSub = null;
    this.topicSub = null;
    this.chatSub = null;

    if (this.client?.active) {
      this.client.deactivate();
    }

    this.client = null;
    this.isConnecting = false;
    this.isConnected.set(false);
    this.gameState.set(null);
    this.gameOver.set(null);
    this.chatMessages.set([]);
    this.combatLog.set([]);
    this.currentGameId = '';
  }

  ngOnDestroy(): void {
    this.disconnect();
  }

  private subscribeToQueue(): void {
    this.userSub = this.client?.subscribe('/user/queue/game-state', (message: IMessage) => {
      try {
        const event: GameEventMessage = JSON.parse(message.body);
        this.handleEvent(event);
      } catch (e) {
        console.error('[WS] Failed to parse queue message:', e);
      }
    }) ?? null;
  }

  private subscribeToTopic(gameId: string): void {
    this.topicSub = this.client?.subscribe(`/topic/game/${gameId}`, (message: IMessage) => {
      try {
        const event: GameEventMessage = JSON.parse(message.body);
        this.handleEvent(event);
      } catch (e) {
        console.error('[WS] Failed to parse topic message:', e);
      }
    }) ?? null;
  }

  private subscribeToChat(gameId: string): void {
    this.chatSub = this.client?.subscribe(`/topic/game/${gameId}/chat`, (message: IMessage) => {
      try {
        const event = JSON.parse(message.body);
        const msg: ChatMessage = event.payload ?? event;
        this.chatMessages.update((prev) => [...prev.slice(-99), msg]);
      } catch (e) {
        console.error('[WS] Failed to parse chat message:', e);
      }
    }) ?? null;
  }

  private enrichGameState(state: GameStateDTO): GameStateDTO {
    if (!state?.players) return state;
    const enriched: GameStateDTO = { ...state, players: {} };
    for (const [id, player] of Object.entries(state.players)) {
      if (!player) continue;
      enriched.players[id] = {
        ...player,
        activePokemon: player.activePokemon ? this.enrichCard(player.activePokemon) : null,
        hand: (player.hand ?? []).map(c => this.enrichCard(c)),
        bench: (player.bench ?? []).map(c => this.enrichCard(c)),
      };
    }
    return enriched;
  }

  private enrichCard(card: ActiveCardDTO): ActiveCardDTO {
    if (!card) return card;
    const baseHp = card.staticCardId ? (this.cardHpCache.get(card.staticCardId) ?? 0) : 0;
    return {
      ...card,
      maxHp: baseHp,
      currentHp: Math.max(0, baseHp - (card.damageCounters ?? 0) * 10),
    };
  }

  private handleEvent(event: GameEventMessage): void {
    const rawType = (event?.type ?? '') as string;

    if (rawType.startsWith('COMBAT_LOG:')) {
      const description = rawType.substring('COMBAT_LOG:'.length);
      const state = this.enrichGameState(event.payload as GameStateDTO);
      this.gameState.set(state);

      const entry: CombatLogEntry = {
        id: ++this.logIdCounter,
        gameId: state.gameId,
        playerId: state.turnPlayerId,
        opponentId: '',
        actionType: 'COMBAT',
        phase: state.turnPhase,
        description,
        timestamp: new Date().toISOString(),
        turnNumber: 0,
      };
      this.combatLog.update(prev => [...prev.slice(-99), entry]);
      return;
    }

    switch (rawType) {
      case 'GAME_STATE_UPDATE':
      case 'TURN_START':
        this.gameState.set(this.enrichGameState(event.payload as GameStateDTO));
        if (rawType === 'TURN_START') {
          this.notifications.info('Your turn!');
        }
        break;

      case 'GAME_OVER':
        this.gameOver.set(event.payload as GameOverPayload);
        break;

      case 'ERROR':
        this.notifications.error(event.payload as string);
        break;

      case 'INFO':
        if (event.payload && typeof event.payload === 'object' && 'players' in (event.payload as unknown as Record<string, unknown>)) {
          this.gameState.set(this.enrichGameState(event.payload as GameStateDTO));
        } else {
          this.notifications.info(event.payload as string);
        }
        break;
    }
  }

  private send(destination: string, payload: Record<string, unknown>): void {
    if (!this.client?.active) {
      console.warn('[WS] Cannot send — not connected');
      return;
    }
    this.client.publish({ destination, body: JSON.stringify(payload) });
  }

  joinGame(gameId: string, playerId: string): void {
    this.send('/app/game.join', { gameId, userId: playerId });
  }

  startGame(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.start', { gameId: this.currentGameId, userId });
  }

  drawCard(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.draw', { gameId: this.currentGameId, userId });
  }

  playCard(cardInstanceId: string, actionType: string, targetInstanceId?: string): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.play', {
      gameId: this.currentGameId,
      userId,
      cardId: cardInstanceId,
      actionType,
      targetInstanceId: targetInstanceId ?? null,
    });
  }

  attack(attackIndex: number): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.attack', {
      gameId: this.currentGameId,
      userId,
      attackIndex,
    });
  }

  retreat(benchTargetInstanceId: string): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.retreat', {
      gameId: this.currentGameId,
      userId,
      benchTargetInstanceId,
    });
  }

  endTurn(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.endTurn', { gameId: this.currentGameId, userId });
  }

  concede(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.concede', { gameId: this.currentGameId, userId });
  }

  sendChat(message: string): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.send('/app/game.chat', { gameId: this.currentGameId, senderId: userId, message });
  }

  getMyId(): string {
    return this.storage.userId();
  }

  getCardImage(staticCardId: string): string {
    const lastDash = staticCardId.lastIndexOf('-');
    const setId = staticCardId.substring(0, lastDash);
    const number = staticCardId.substring(lastDash + 1);
    return `https://images.pokemontcg.io/${setId}/${number}.png`;
  }
}
