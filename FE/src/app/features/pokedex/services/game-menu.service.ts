import { Injectable, computed, inject, signal, effect } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  MenuItem,
  MenuState,
  ScreenType,
  ScreenContent,
  Language,
  Deck,
} from '../../../shared/models/menu.models';
import { ApiService, ApiDeck } from '../../../shared/services/api.service';
import { StorageService } from '../../../shared/services/storage.service';
import { map, catchError, switchMap, filter } from 'rxjs/operators';
import { of, Subject } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class GameMenuService {
  private readonly api = inject(ApiService);
  private readonly storage = inject(StorageService);

  readonly isAuthenticated = this.storage.isAuthenticated;

  private readonly refreshDecks$ = new Subject<void>();
  private readonly deckRefreshSub = this.refreshDecks$.pipe(
    switchMap(() => {
      const userId = this.storage.userId();
      if (!userId) {
        this.decks.set([]);
        return of([] as Deck[]);
      }
      return this.api.getDecks(userId).pipe(
        map(decks => decks.map(d => this.mapDeck(d))),
        catchError(() => of([] as Deck[])),
      );
    }),
  ).subscribe(decks => this.decks.set(decks));

  constructor() {
    effect(() => {
      if (this.isAuthenticated()) {
        this.refreshDecks();
      }
    });
  }

  // ── Default state ────────────────────────────────────────────
  private readonly state = signal<MenuState>({
    currentSection: this.isAuthenticated() ? 'welcome' : 'login',
    selectedIndex: 0,
    showLanguageModal: false,
    focusPanel: 'menu',
  });

  readonly gameWaitingId = signal<string | null>(null);

  // ── Menu items ───────────────────────────────────────────────
  private readonly authItems: MenuItem[] = [
    { id: 'login',           label: 'menu.login',                icon: '🔑', route: null,  enabled: true },
    { id: 'register',        label: 'menu.register',             icon: '📝', route: null,  enabled: true },
  ];

  private readonly mainItems: MenuItem[] = [
    { id: 'profile',         label: 'menu.profile',              icon: '👤', route: null,  enabled: true },
    { id: 'friends',         label: 'menu.friends',              icon: '👥', route: null,  enabled: true },
    { id: 'lobbies',         label: 'menu.lobbies',              icon: '⚔️', route: null,  enabled: true },
    { id: 'match-history',   label: 'menu.matchHistory',         icon: '📊', route: null,  enabled: true },
    { id: 'deck-selection',  label: 'menu.deckSelection',        icon: '🃏', route: null,  enabled: true },
    { id: 'card-viewer',     label: 'menu.cardViewer',           icon: '🔍', route: '/card-viewer',   enabled: true },
    { id: 'rules',           label: 'menu.rules',                icon: '📖', route: '/rules',    enabled: true },
    { id: 'whosthatpokemon', label: "menu.whosThatPokemon",      icon: '❓', route: '/whosthatpokemon', enabled: true },
    { id: 'logout',          label: 'menu.logout',               icon: '🚪', route: null,  enabled: true },
  ];

  private readonly items = computed(() =>
    this.isAuthenticated() ? this.mainItems : this.authItems,
  );

  readonly availableLanguages: Language[] = [
    { code: 'en', name: 'English', flag: '🇬🇧' },
    { code: 'es', name: 'Español', flag: '🇪🇸' },
    { code: 'fr', name: 'Français', flag: '🇫🇷' },
    { code: 'de', name: 'Deutsch', flag: '🇩🇪' },
  ];

  // ── Live data from backend ───────────────────────────────────
  readonly decks = signal<Deck[]>([]);

  readonly rawCards = toSignal(
    this.api.getAllCards().pipe(
      catchError(() => of([])),
    ),
    { initialValue: [] },
  );

  /**
   * O(1) card lookup map built from rawCards.
   * Replaces linear .find() calls when searching by ID.
   * Memoized per rawCards change.
   */
  readonly cardMap = computed(() => {
    const map = new Map<string, any>();
    for (const card of this.rawCards()) {
      map.set(card.id, card);
    }
    return map;
  });

  // ── Computed signals ─────────────────────────────────────────
  readonly currentSection = computed(() => this.state().currentSection);
  readonly selectedIndex   = computed(() => this.state().selectedIndex);
  readonly showLanguageModal = computed(() => this.state().showLanguageModal);
  readonly focusPanel      = computed(() => this.state().focusPanel);
  readonly allSections     = computed(() => this.items());
  readonly enabledItems    = computed(() => this.items().filter(i => i.enabled));
  readonly visibleItems    = computed(() => this.items());

  readonly selectedItem = computed(() =>
    this.items()[this.state().selectedIndex] ?? null,
  );

  readonly screenContent = computed<ScreenContent>(() => {
    const section = this.state().currentSection;
    const data = this.getScreenData(section);
    return { type: section, data };
  });

  // ── Navigation ───────────────────────────────────────────────
  selectPreviousItem(): void {
    const items = this.visibleItems();
    if (!items.length) return;
    const current = this.state().selectedIndex;
    let next = (current - 1 + items.length) % items.length;
    while (next !== current && !items[next].enabled) {
      next = (next - 1 + items.length) % items.length;
    }
    this.state.update(s => ({ ...s, selectedIndex: next }));
  }

  selectNextItem(): void {
    const items = this.visibleItems();
    if (!items.length) return;
    const current = this.state().selectedIndex;
    let next = (current + 1) % items.length;
    while (next !== current && !items[next].enabled) {
      next = (next + 1) % items.length;
    }
    this.state.update(s => ({ ...s, selectedIndex: next }));
  }

  selectIndex(index: number): void {
    this.state.update(s => ({ ...s, selectedIndex: index }));
  }

  selectCurrentItem(): MenuItem | null {
    const item = this.selectedItem();
    if (!item?.enabled) return null;

    if (item.id === 'logout') {
      this.state.update(s => ({ ...s, currentSection: 'logout' }));
      return null;
    }

    if (item.route) {
      return item;
    }
    this.state.update(s => ({
      ...s,
      currentSection: item.id as ScreenType,
    }));
    return null;
  }

  confirmLogout(): void {
    this.logOut();
  }

  cancelLogout(): void {
    this.state.update(s => ({ ...s, currentSection: 'welcome' }));
  }

  openSection(id: string): void {
    this.state.update(s => ({ ...s, currentSection: id as ScreenType }));
  }

  focusContent(): void {
    this.state.update(s => ({ ...s, focusPanel: 'content' }));
  }
  focusMenu(): void {
    this.state.update(s => ({ ...s, focusPanel: 'menu' }));
  }
  toggleFocus(): void {
    this.state.update(s => ({
      ...s,
      focusPanel: s.focusPanel === 'menu' ? 'content' : 'menu',
    }));
  }

  goBackToMenu(): void {
    this.gameWaitingId.set(null);
    this.storage.clearActiveGameId();
    this.state.update(s => ({ ...s, currentSection: 'welcome' }));
  }

  openGameWaiting(gameId: string): void {
    this.gameWaitingId.set(gameId);
    this.storage.setActiveGameId(gameId);
    this.state.update(s => ({ ...s, currentSection: 'game-waiting' }));
  }

  cancelWaiting(): void {
    this.gameWaitingId.set(null);
    this.storage.clearActiveGameId();
    this.state.update(s => ({ ...s, currentSection: 'lobbies' }));
  }

  // ── Language modal ───────────────────────────────────────────
  openLanguageModal(): void {
    this.state.update(s => ({ ...s, showLanguageModal: true }));
  }
  closeLanguageModal(): void {
    this.state.update(s => ({ ...s, showLanguageModal: false }));
  }

  // ── Data per screen ──────────────────────────────────────────
  private getScreenData(type: ScreenType): unknown {
    switch (type) {
      case 'deck-selection':
        return { decks: this.decks() };
      default:
        return null;
    }
  }

  refreshDecks(): void {
    this.refreshDecks$.next();
  }

  private mapDeck(dto: ApiDeck): Deck {
    const cardMap = this.cardMap();
    const energyCounts: Record<string, number> = {};
    let totalEnergy = 0;

    for (const cardId of dto.staticCardIds ?? []) {
      const c = cardMap.get(cardId);  // O(1) lookup instead of .find()
      if (c?.energyType) {
        const t = c.energyType;
        const key = t.charAt(0).toUpperCase() + t.slice(1).toLowerCase();
        energyCounts[key] = (energyCounts[key] ?? 0) + 1;
        totalEnergy++;
      }
    }

    const energyDistribution = Object.entries(energyCounts).map(([type, count]) => ({
      type,
      percentage: totalEnergy > 0 ? Math.round((count / totalEnergy) * 100) : 0,
    }));

    return {
      id: dto.id,
      name: dto.name,
      cardCount: dto.staticCardIds?.length ?? 0,
      isActive: false,
      energyDistribution,
    };
  }

  // ── Auth ──────────────────────────────────────────────────────
  logIn(userId: string, username: string): void {
    this.storage.setUserId(userId);
    this.storage.setUsername(username);
    this.storage.setAuthState(true);
    this.refreshDecks();
    this.state.update(s => ({ ...s, currentSection: 'welcome', selectedIndex: 0 }));
  }

  logOut(): void {
    this.storage.setUserId('');
    this.storage.setAuthState(false);
    this.decks.set([]);
    this.state.update(s => ({ ...s, currentSection: 'welcome', selectedIndex: 0 }));
  }
}
