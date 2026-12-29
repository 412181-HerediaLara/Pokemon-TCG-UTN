import { ChangeDetectionStrategy, Component, inject, signal, computed, OnInit, OnDestroy, DestroyRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { ApiService, ApiDeck } from '../../shared/services/api.service';
import { StorageService } from '../../shared/services/storage.service';
import { GameMenuService } from '../pokedex/services/game-menu.service';
import { NotificationService } from '../../core/services/notification.service';
import { PokeballLoader } from '../../shared/components/pokeball-loader/pokeball-loader';
import type { LobbyRoom } from '../../shared/models/menu.models';
import { TranslatePipe } from '@ngx-translate/core';
import { DeckCodeService } from '../../shared/services/deck-code.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-lobby',
  imports: [PokeballLoader, TranslatePipe],
  templateUrl: './lobby.html',
  styleUrl: './lobby.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Lobby implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly storage = inject(StorageService);
  private readonly menu = inject(GameMenuService);
  private readonly notifications = inject(NotificationService);
  private readonly deckCode = inject(DeckCodeService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly rooms = signal<LobbyRoom[]>([]);
  readonly loading = signal(true);
  readonly creating = signal(false);
  readonly importing = signal(false);
  readonly matchCodeInput = signal('');
  readonly userDecks = signal<ApiDeck[]>([]);
  readonly selectedDeckId = signal<string | null>(null);
  readonly hasDecks = computed(() => this.userDecks().length > 0);

  private safetyTimer: ReturnType<typeof setTimeout> | null = null;

  ngOnInit(): void {
    this.checkAndRejoinActiveGame();
    this.loadRooms();
    this.loadDecks();
  }

  ngOnDestroy(): void {
    if (this.safetyTimer) {
      clearTimeout(this.safetyTimer);
      this.safetyTimer = null;
    }
  }

  loadRooms(): void {
    this.loading.set(true);
    if (this.safetyTimer) clearTimeout(this.safetyTimer);
    this.safetyTimer = setTimeout(() => this.loading.set(false), 15000);
    this.api.getLobbyRooms().pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (rooms) => {
        if (this.safetyTimer) { clearTimeout(this.safetyTimer); this.safetyTimer = null; }
        this.rooms.set(rooms);
        this.loading.set(false);
        this.tryRejoinFromRooms(rooms);
      },
      error: () => {
        if (this.safetyTimer) { clearTimeout(this.safetyTimer); this.safetyTimer = null; }
        this.loading.set(false);
      },
    });
  }

  private checkAndRejoinActiveGame(): void {
    const storedGameId = this.storage.activeGameId();
    if (!storedGameId) return;

    this.api.getGame(storedGameId).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (game) => {
        if (game.phase === 'AWAITING_PLAYERS' || game.phase === 'SETUP') {
          this.menu.openGameWaiting(game.gameId);
        } else if (game.phase === 'ACTIVE_PLAY') {
          this.storage.clearActiveGameId();
          this.router.navigate(['/gameboard'], { queryParams: { gameId: game.gameId } });
        } else {
          this.storage.clearActiveGameId();
        }
      },
      error: () => {
        this.storage.clearActiveGameId();
      },
    });
  }

  private tryRejoinFromRooms(rooms: LobbyRoom[]): void {
    if (this.storage.activeGameId()) return;

    const userId = this.storage.userId();
    if (!userId) return;

    const myRoom = rooms.find(
      r => (r.hostId === userId || r.player2Id === userId) &&
           (r.phase === 'AWAITING_PLAYERS' || r.phase === 'SETUP')
    );
    if (myRoom) {
      this.menu.openGameWaiting(myRoom.gameId);
    }
  }

  loadDecks(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.api.getDecks(userId).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (decks) => {
        this.userDecks.set(decks);
        if (decks.length > 0 && !this.selectedDeckId()) {
          this.selectedDeckId.set(decks[0].id);
        }
      },
      error: () => {},
    });
  }

  createGame(): void {
    const userId = this.storage.userId();
    if (!userId || this.creating()) return;
    if (!this.hasDecks()) {
      this.notifications.error('You need a deck to play. Create one in Deck Builder.');
      return;
    }

    this.creating.set(true);
    this.api.createGame(userId, this.selectedDeckId() ?? undefined).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (res) => {
        this.creating.set(false);
        this.menu.openGameWaiting(res.gameId);
      },
      error: (err) => {
        this.creating.set(false);
        const msg = err?.error?.message || 'Error creating game';
        if (msg.toLowerCase().includes('already has an open game')) {
          this.checkAndRejoinActiveGame();
          this.loadRooms();
          return;
        }
        this.notifications.error(msg);
      },
    });
  }

  joinByMatchCode(): void {
    const userId = this.storage.userId();
    const code = this.matchCodeInput().trim().toUpperCase();
    if (!userId || !code) return;
    if (!this.hasDecks()) {
      this.notifications.error('You need a deck to play. Create one in Deck Builder.');
      return;
    }

    const room = this.rooms().find(r => r.matchCode === code);
    if (!room) {
      this.notifications.error('Match code not found');
      return;
    }
    if (room.hostId === userId) {
      this.notifications.error('Cannot join your own game');
      return;
    }
    if (room.phase !== 'AWAITING_PLAYERS') {
      this.notifications.error('Game is not accepting players');
      return;
    }

    this.api.joinGame(room.gameId, userId, this.selectedDeckId() ?? undefined).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: () => {
        this.menu.openGameWaiting(room.gameId);
      },
      error: (err) => {
        const msg = err?.error?.message || 'Error joining game';
        this.notifications.error(msg);
      }
    });
  }

  joinGame(room: LobbyRoom): void {
    const userId = this.storage.userId();
    if (!userId) return;
    if (!this.hasDecks()) {
      this.notifications.error('You need a deck to play. Create one in Deck Builder.');
      return;
    }

    if (room.hostId === userId) {
      this.notifications.error('Cannot join your own game');
      return;
    }

    this.api.joinGame(room.gameId, userId, this.selectedDeckId() ?? undefined).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: () => {
        this.menu.openGameWaiting(room.gameId);
      },
      error: (err) => {
        const msg = err?.error?.message || 'Error joining game';
        this.notifications.error(msg);
      }
    });
  }

  // ─── Nuevo método: Importar mazo desde código ──────────────────────

  /** Importa un mazo desde un código, lo guarda y lo deja disponible para la partida */
  importDeckFromCode(): void {
    const code = prompt('Paste the deck code:');
    if (!code) return;

    this.importing.set(true);
    try {
      const ids = this.deckCode.importDeck(code);
      if (ids.length === 0) {
        this.notifications.error('No cards found in the code.');
        this.importing.set(false);
        return;
      }

      const userId = this.storage.userId();
      if (!userId) {
        this.notifications.error('User not authenticated.');
        this.importing.set(false);
        return;
      }

      // Crear un nuevo mazo con las cartas del código
      this.api.createDeck({
        name: `Imported Deck ${new Date().toLocaleString()}`,
        userId,
        staticCardIds: ids,
      }).subscribe({
        next: () => {
          this.importing.set(false);
          this.notifications.success('Deck imported successfully!');
          this.api.invalidateDecksCache();
          this.loadDecks();
          // Opcional: redirigir al constructor de mazos para verlo
          // this.menu.openDeckBuilder();
        },
        error: (err) => {
          this.importing.set(false);
          const msg = err?.error?.message || 'Error saving imported deck';
          this.notifications.error(msg);
        }
      });
    } catch (e) {
      this.importing.set(false);
      this.notifications.error('Invalid deck code. Please check and try again.');
    }
  }
}
