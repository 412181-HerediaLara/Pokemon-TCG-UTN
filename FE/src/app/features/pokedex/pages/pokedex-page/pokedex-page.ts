import { ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, OnDestroy, signal, viewChild, DestroyRef } from '@angular/core';

import { Router } from '@angular/router';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { HttpContext } from '@angular/common/http';
import { interval, Subscription } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { GameMenuService } from '../../services/game-menu.service';
import { TransitionService } from '../../../../shared/services/transition.service';
import { AudioService } from '../../../../shared/services/audio.service';
import { StorageService } from '../../../../shared/services/storage.service';
import { ApiService, ApiDeck } from '../../../../shared/services/api.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { SUPPRESS_ERROR_NOTIFICATION } from '../../../../core/interceptors/error.interceptor';
import { Profile } from '../../../profile/profile';
import { Lobby } from '../../../lobby/lobby';
import { MatchHistory } from '../../../match-history/match-history';
import { DeckSelection } from '../../../deck-selection/deck-selection';
import { MatchResult } from '../../../match-result/match-result';
import { Auth } from '../../../auth/auth';
import { FriendList } from '../../../friend-list/friend-list';
import { PokeballLoader } from '../../../../shared/components/pokeball-loader/pokeball-loader';

@Component({
  selector: 'app-pokedex-page',
  imports: [
    Profile,
    Lobby,
    MatchHistory,
    DeckSelection,
    MatchResult,
    Auth,
    FriendList,
    PokeballLoader,
    TranslatePipe,
],
  templateUrl: './pokedex-page.html',
  styleUrl: './pokedex-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    'role': 'application',
    'aria-label': 'Pokédex Main Menu',
    '(window:keydown)': 'onKeydown($event)',
  },
})
export class PokedexPage implements OnDestroy {
  private readonly menu = inject(GameMenuService);
  private readonly transitionSvc = inject(TransitionService);
  private readonly audio = inject(AudioService);
  private readonly storage = inject(StorageService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly translate = inject(TranslateService);
  private readonly notifications = inject(NotificationService);
  private readonly rightScreen = viewChild<ElementRef<HTMLElement>>('rightScreen');
  private readonly menuContainer = viewChild<ElementRef<HTMLElement>>('menuContainer');

  private waitingPollSub: Subscription | null = null;
  private readonly destroyRef = inject(DestroyRef);

  readonly languages = this.menu.availableLanguages;
  readonly menuItems = this.menu.allSections;
  readonly visibleItems = this.menu.visibleItems;
  readonly selectedIndex = this.menu.selectedIndex;
  readonly currentSection = this.menu.currentSection;
  readonly showLanguageModal = this.menu.showLanguageModal;
  readonly focusPanel = this.menu.focusPanel;
  readonly screenContent = this.menu.screenContent;
  readonly isTransitioning = this.transitionSvc.isTransitioning;
  readonly isMuted = computed(() => this.storage.audioMuted());
  readonly isBgmPlaying = computed(() => this.audio.bgmPlaying());
  readonly zoom = computed(() => this.storage.zoomLevel());
  readonly waitingGameId = this.menu.gameWaitingId;

  readonly waitingDecks = signal<ApiDeck[]>([]);
  readonly waitingSelectedDeckId = signal<string | null>(null);
  readonly waitingDeckConfirmed = signal(false);
  readonly waitingMatchCode = signal<string | null>(null);

  readonly pokedexState = signal<'off' | 'booting' | 'on' | 'shuttingDown'>('on');
  readonly isPowered = computed(() => this.pokedexState() === 'on' || this.pokedexState() === 'booting');
  readonly isBooting = computed(() => this.pokedexState() === 'booting');
  readonly isShuttingDown = computed(() => this.pokedexState() === 'shuttingDown');
  readonly ledRed = computed(() => this.isPowered());
  readonly ledBlue = computed(() => this.pokedexState() === 'on');
  readonly cameraAngle = signal<'center' | 'left' | 'right'>('center');

  readonly pokedexOpen = signal(true);

  constructor() {
    effect(() => {
      if (this.currentSection() !== 'welcome') {
        setTimeout(() => {
          this.rightScreen()?.nativeElement?.scrollTo({ top: 0, behavior: 'smooth' });
        }, 50);
      }
    });
    effect(() => {
      const idx = this.selectedIndex();
      const el = this.menuContainer()?.nativeElement;
      if (el) {
        const active = el.querySelector('.main-menu__row.active') as HTMLElement | null;
        active?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
      }
    });
    effect(() => {
      const gameId = this.waitingGameId();
      if (gameId) {
        this.loadWaitingDecks();
        this.startWaitingPoll(gameId);
        this.api.getGame(gameId).pipe(
          takeUntilDestroyed(this.destroyRef)
        ).subscribe({
          next: (game: any) => {
            if (game.matchCode) this.waitingMatchCode.set(game.matchCode);
          },
          error: (err) => console.warn('[Pokedex] Could not fetch match code:', err?.message),
        });
      } else {
        this.waitingDeckConfirmed.set(false);
        this.waitingSelectedDeckId.set(null);
        this.waitingMatchCode.set(null);
        this.stopWaitingPoll();
      }
    });
  }

  ngOnDestroy(): void {
    this.stopWaitingPoll();
  }

  private startWaitingPoll(gameId: string): void {
    this.stopWaitingPoll();
    this.waitingPollSub = interval(3000).pipe(
      switchMap(() => this.api.getGame(gameId)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (game) => {
        if (game.phase === 'CANCELLED') {
          this.stopWaitingPoll();
          this.menu.cancelWaiting();
          return;
        }
        if (game.phase !== 'AWAITING_PLAYERS') {
          this.stopWaitingPoll();
          this.menu.gameWaitingId.set(null);
          this.storage.clearActiveGameId();
          this.router.navigate(['/gameboard'], { queryParams: { gameId } })
            .catch(err => console.warn('[Pokedex] Navigate to gameboard failed, retrying:', err?.message));
        }
      },
      error: (err) => console.warn('[Pokedex] Polling error, will retry:', err?.message),
    });
  }

  private stopWaitingPoll(): void {
    this.waitingPollSub?.unsubscribe();
    this.waitingPollSub = null;
  }

  cancelWaitingGame(): void {
    const gameId = this.waitingGameId();
    if (gameId) {
      this.api.cancelGame(gameId, this.storage.userId()).subscribe({
        next: () => this.menu.cancelWaiting(),
        error: () => this.menu.cancelWaiting(),
      });
    } else {
      this.menu.cancelWaiting();
    }
  }

  loadWaitingDecks(): void {
    const userId = this.storage.userId();
    if (!userId) return;
    this.api.getDecks(userId).pipe(
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: (decks) => {
        this.waitingDecks.set(decks);
        if (decks.length > 0 && !this.waitingSelectedDeckId()) {
          this.waitingSelectedDeckId.set(decks[0].id);
        }
      },
      error: () => this.notifications.error('Failed to load decks'),
    });
  }

  selectWaitingDeck(deckId: string): void {
    this.waitingSelectedDeckId.set(deckId);
  }

  confirmWaitingDeck(): void {
    const gameId = this.waitingGameId();
    const userId = this.storage.userId();
    const deckId = this.waitingSelectedDeckId();
    if (!gameId || !userId || !deckId) return;

    const ctx = new HttpContext().set(SUPPRESS_ERROR_NOTIFICATION, true);
    this.api.setDeck(gameId, userId, deckId, ctx).subscribe({
      next: () => {
        this.waitingDeckConfirmed.set(true);
      },
      error: (err) => {
        const msg = err?.message || err?.error?.message || '';
        if (msg.includes('not waiting') || msg.includes('not accepting')) {
          this.waitingDeckConfirmed.set(true);
          this.stopWaitingPoll();
          this.menu.gameWaitingId.set(null);
          this.router.navigate(['/gameboard'], { queryParams: { gameId } });
        } else {
          this.notifications.error(msg || 'Error setting deck');
        }
      },
    });
  }

  readonly joystickDirection = signal<'top' | 'bottom' | 'left' | 'right' | null>(null);

  onPokedexBodyClick(): void {
    if (!this.pokedexOpen()) {
      this.pokedexOpen.set(true);
      this.audio.play('click');
    }
  }

  toggleCloseWithBlackButton(): void {
    if (this.pokedexOpen()) {
      this.pokedexOpen.set(false);
      this.audio.play('click');
    }
  }

  // ── Keyboard ────────────────────────────────────────────────
  onKeydown(event: KeyboardEvent): void {
    if (this.isTransitioning()) return;

    if (this.showLanguageModal()) {
      if (event.key === 'Escape') this.menu.closeLanguageModal();
      event.preventDefault();
      return;
    }

    if (!this.pokedexOpen()) {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        this.pokedexOpen.set(true);
        this.audio.play('click');
      }
      return;
    }

    if (this.focusPanel() === 'content') {
      if (event.key === 'ArrowLeft') {
        event.preventDefault();
        this.menu.focusMenu();
        this.audio.play('click');
        return;
      }
      return;
    }

    if (
      (this.currentSection() === 'login' || this.currentSection() === 'register') &&
      (event.key === 'Enter' || event.key === ' ')
    ) {
      return;
    }

    switch (event.key) {
      case 'ArrowUp':
        event.preventDefault();
        this.menu.selectPreviousItem();
        this.audio.play('click');
        break;
      case 'ArrowDown':
        event.preventDefault();
        this.menu.selectNextItem();
        this.audio.play('click');
        break;
      case 'ArrowRight':
        event.preventDefault();
        this.menu.focusContent();
        this.audio.play('click');
        break;
      case 'Enter':
      case ' ':
        event.preventDefault();
        this.audio.play('select');
        this.activateSelectedItem();
        break;
      case 'Escape':
        event.preventDefault();
        if (this.currentSection() !== 'welcome') {
          this.menu.goBackToMenu();
        } else {
          this.pokedexOpen.set(false);
        }
        break;
    }
  }

  onContentPanelClick(): void {
    if (this.focusPanel() === 'menu') {
      this.menu.focusContent();
    }
  }

  selectItem(index: number): void {
    const items = this.visibleItems();
    const item = items[index];
    if (!item?.enabled) return;
    this.menu.selectIndex(index);
    this.audio.play('select');
    this.openItem(item);
  }

  private activateSelectedItem(): void {
    const item = this.menu.selectCurrentItem();
    if (item) this.openItem(item);
  }

  private openItem(item: { route: string | null; id: string }): void {
    if (item.route) {
      this.transitionSvc.navigateWithTransition(item.route);
    } else {
      this.menu.openSection(item.id);
    }
  }

  // ── 3D Pokedex controls ─────────────────────────────────────
  rotateCamera(direction: 'left' | 'center' | 'right'): void {
    this.cameraAngle.set(direction);
    this.audio.play('click');
  }

  powerPress(): void {
    const state = this.pokedexState();
    if (state === 'on') {
      this.pokedexState.set('shuttingDown');
      setTimeout(() => {
        this.pokedexState.set('off');
        this.menu.goBackToMenu();
      }, 600);
    } else if (state === 'off') {
      this.pokedexState.set('booting');
      this.audio.play('select');
      setTimeout(() => {
        this.pokedexState.set('on');
      }, 1000);
    }
  }

  // ── Button handlers ─────────────────────────────────────────
  zoomOut(): void {
    const next = Math.max(30, this.zoom() - 10);
    this.storage.setZoom(next);
    this.audio.play('click');
  }

  zoomIn(): void {
    const next = Math.min(150, this.zoom() + 10);
    this.storage.setZoom(next);
    this.audio.play('click');
  }

  resetZoom(): void {
    this.storage.setZoom(100);
    this.audio.play('click');
  }

  toggleAudio(): void {
    this.audio.toggleBGM();
  }

  playButtonSound(): void {
    this.audio.play('button');
  }

  openLanguage(): void {
    this.menu.openLanguageModal();
    this.audio.play('click');
  }

  closeLanguageModal(): void {
    this.menu.closeLanguageModal();
  }

  openGitHub(): void {
    window.open('https://github.com/2026-P3-BE/tpi-pokemon-2w2-10', '_blank');
    this.audio.play('click');
  }

  selectLanguage(code: string): void {
    this.storage.setLanguage(code);
    this.translate.use(code);
    this.menu.closeLanguageModal();
    this.audio.play('select');
  }

  goBackFromSection(): void {
    this.menu.goBackToMenu();
  }

  confirmLogout(): void {
    this.menu.confirmLogout();
  }

  cancelLogout(): void {
    this.menu.cancelLogout();
  }

  // ── Joystick ─────────────────────────────────────────────────
  handleJoystick(direction: 'top' | 'bottom' | 'left' | 'right'): void {
    if (this.isTransitioning()) return;
    if (this.showLanguageModal()) return;
    this.joystickDirection.set(direction);

    if (!this.pokedexOpen()) {
      if (direction === 'top' || direction === 'bottom') {
        this.pokedexOpen.set(true);
        this.audio.play('click');
      }
      return;
    }

    if (this.focusPanel() === 'menu') {
      switch (direction) {
        case 'top':
          this.menu.selectPreviousItem();
          break;
        case 'bottom':
          this.menu.selectNextItem();
          break;
        case 'right':
          this.menu.focusContent();
          break;
        case 'left':
          break;
      }
    } else {
      if (direction === 'left') {
        this.menu.focusMenu();
      }
    }
    this.audio.play('click');
  }

  onJoystickRelease(): void {
    this.joystickDirection.set(null);
  }
}
