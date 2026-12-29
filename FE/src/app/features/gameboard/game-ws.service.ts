import { Injectable, signal, inject } from '@angular/core';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { StorageService } from '../../shared/services/storage.service';
import { NotificationService } from '../../core/services/notification.service';
import { GameStateDTO, GameOverDTO } from './gameboard.types';

@Injectable({ providedIn: 'root' })
export class GameWsService {
  private readonly storage = inject(StorageService);
  private readonly notify = inject(NotificationService);

  readonly gameState = signal<GameStateDTO | null>(null);
  readonly gameOver = signal<GameOverDTO | null>(null);
  readonly combatLog = signal<string[]>([]);
  readonly chatMessages = signal<string[]>([]);
  readonly connected = signal(false);
  readonly error = signal<string | null>(null);
  readonly gameError = signal<string | null>(null);

  private client: Client | null = null;
  private gameId = '';
  private userId = '';
  private mulliganNotified = false;

  connect(gameId: string, userId: string): void {
    if (this.client?.connected) {
      this.sendJoin();
      return;
    }

    this.gameId = gameId;
    this.userId = userId;
    const token = this.storage.getAccessToken() ?? '';

    this.client = new Client({
      webSocketFactory: () => new SockJS('/game-ws') as any,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 3000,
      onConnect: () => {
        this.connected.set(true);
        this.error.set(null);

        // Personal game state updates (fog-of-war filtered)
        this.client!.subscribe(`/user/queue/game-state`, (msg: IMessage) => {
          this.handleMessage(msg);
        });

        // Server-side game action errors (e.g. invalid move)
        this.client!.subscribe(`/user/queue/errors`, (msg: IMessage) => {
          try {
            const err = JSON.parse(msg.body);
            this.gameError.set(err?.message ?? err?.payload?.message ?? msg.body);
          } catch {
            this.gameError.set(msg.body);
          }
        });

        // Game-over broadcast
        this.client!.subscribe(`/topic/game/${gameId}`, (msg: IMessage) => {
          this.handleMessage(msg);
        });

        // Chat
        this.client!.subscribe(`/topic/game/${gameId}/chat`, (msg: IMessage) => {
          try {
            const ev = JSON.parse(msg.body);
            const chat = ev.payload;
            const line = `${chat.senderName ?? chat.senderId}: ${chat.message}`;
            this.chatMessages.update(l => [...l, line].slice(-99));
          } catch { /* ignore */ }
        });

        this.sendJoin();
      },
      onDisconnect: () => {
        this.connected.set(false);
      },
      onStompError: (frame) => {
        this.error.set(frame.headers['message'] ?? 'WebSocket error');
        this.connected.set(false);
      },
    });

    this.client.activate();
  }

  disconnect(): void {
    this.client?.deactivate();
    this.client = null;
    this.connected.set(false);
    this.gameState.set(null);
    this.gameOver.set(null);
    this.combatLog.set([]);
    this.chatMessages.set([]);
    this.mulliganNotified = false;
  }

  // ── Outgoing actions ──────────────────────────────────────────────────────

  sendJoin(): void {
    this.send('/app/game.join', {});
  }

  startGame(): void {
    this.send('/app/game.start', {});
  }

  drawCard(): void {
    this.send('/app/game.draw', {});
  }

  playCard(cardId: string, actionType: string, targetInstanceId?: string): void {
    this.send('/app/game.play', { cardId, actionType, targetInstanceId });
  }

  attack(attackIndex: number): void {
    this.send('/app/game.attack', { attackIndex });
  }

  retreat(benchTargetInstanceId: string): void {
    this.send('/app/game.retreat', { benchTargetInstanceId });
  }

  endTurn(): void {
    this.send('/app/game.endTurn', {});
  }

  concede(): void {
    this.send('/app/game.concede', {});
  }

  promoteBench(benchInstanceId: string): void {
    this.send('/app/game.promote', { benchInstanceId });
  }

  sendChat(message: string, senderName: string): void {
    if (!this.client?.connected) return;
    this.client.publish({
      destination: '/app/game.chat',
      body: JSON.stringify({
        gameId: this.gameId,
        senderId: this.userId,
        senderName,
        message,
      }),
    });
  }

  // ── Private helpers ───────────────────────────────────────────────────────

  private send(destination: string, extra: Record<string, unknown>): void {
    if (!this.client?.connected) return;
    this.client.publish({
      destination,
      body: JSON.stringify({
        gameId: this.gameId,
        userId: this.userId,
        ...extra,
      }),
    });
  }

  private handleMessage(msg: IMessage): void {
    try {
      const ev = JSON.parse(msg.body) as { type: string; payload: any; timestamp?: string };

      if (ev.type === 'GAME_OVER') {
        const over = ev.payload as GameOverDTO;
        this.gameOver.set(over);
        const winnerId = over?.result?.winnerId ?? (over as any)?.winnerId;
        this.notify.info(winnerId === this.userId ? 'You won!' : 'You lost!');
        return;
      }

      if (ev.type === 'COMBAT_LOG') {
        if (typeof ev.payload === 'string' && ev.payload) {
          const logLine = ev.payload as string;
          this.combatLog.update(l => [...l, logLine].slice(-50));
          if (logLine.toLowerCase().includes('knocked out')) {
            this.notify.info('A Pokémon was knocked out!');
          }
          if (logLine.toLowerCase().includes('prize')) {
            this.notify.info('Prize card taken!');
          }
        }
        return;
      }

      // All state-bearing events update the game state
      if (ev.payload?.gameId || ev.payload?.players) {
        const state = ev.payload as GameStateDTO;
        this.gameState.set(state);
        if (!this.mulliganNotified) {
          this.mulliganNotified = true;
          const me = state.players?.[this.userId];
          if (me && (me.mulligansReceived ?? 0) > 0) {
            this.notify.info(`You received ${me.mulligansReceived} extra card(s) due to opponent mulligan!`);
          }
        }
      }
    } catch (e) {
      console.error('Error parsing WS message', e);
    }
  }
}
