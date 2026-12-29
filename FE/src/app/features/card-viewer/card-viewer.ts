import { ChangeDetectionStrategy, Component, inject, OnInit, signal, computed, DestroyRef } from '@angular/core';
import { TransitionService } from '../../shared/services/transition.service';
import { ApiService } from '../../shared/services/api.service';
import { HoloCard } from '../../shared/components/holo-card/holo-card';
import { PokeballLoader } from '../../shared/components/pokeball-loader/pokeball-loader';
import { PokeballHome } from '../../shared/components/pokeball-home/pokeball-home';
import type { Card } from '../../shared/models/card.models';
import { energyColor } from '../../shared/utils/color.utils';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-card-viewer',
  imports: [HoloCard, PokeballLoader, PokeballHome],
  template: `
    @if (loading()) {
      <app-pokeball-loader mode="inline" />
    } @else {
      <div class="cv-root" role="main" aria-label="Card Browser">
        <app-pokeball-home />
        <header class="cv-header">
          <button class="cv-btn cv-btn--back" (click)="goBack()" aria-label="Back to menu">
            <span aria-hidden="true">&#x2190;</span> Back
          </button>
          <h1 class="cv-title">Card Browser</h1>
          <span class="cv-count">{{ filteredCards().length }} cards</span>
        </header>

        <div class="cv-controls">
          <div class="cv-search">
            <input
              type="search"
              class="cv-search-input"
              placeholder="Search cards by name..."
              (input)="onSearchInput($any($event.target).value)"
              aria-label="Search cards"
            />
          </div>
          <div class="cv-filters">
            <select class="cv-select" (change)="onTypeFilter($any($event.target).value)" aria-label="Filter by type">
              <option value="ALL">All Types</option>
              <option value="POKEMON">Pok\u00e9mon</option>
              <option value="TRAINER">Trainer</option>
              <option value="ENERGY">Energy</option>
            </select>
            <select class="cv-select" (change)="onStageFilter($any($event.target).value)" aria-label="Filter by stage">
              <option value="ALL">All Stages</option>
              <option value="BASIC">Basic</option>
              <option value="STAGE_1">Stage 1</option>
              <option value="STAGE_2">Stage 2</option>
            </select>
          </div>
        </div>

        <div class="cv-grid">
          @for (card of pagedCards(); track card.id) {
            <div class="cv-card" (click)="openCardDetail(card)" [style.background]="cardGradient(card)" role="button" tabindex="0" (keydown.enter)="openCardDetail(card)" (keydown.space)="openCardDetail(card)">
              @if (card.imageSmall) {
                <img [src]="card.imageSmall" [alt]="card.name" class="cv-card-img" loading="lazy" />
              } @else {
                <div class="cv-card-placeholder">
                  <span class="cv-card-letter">{{ card.name[0] }}</span>
                </div>
              }
              <div class="cv-card-name-bar">
                <span class="cv-card-name">{{ card.name }}</span>
              </div>
            </div>
          } @empty {
            <div class="cv-empty">
              <p>No cards match your filters.</p>
              <button class="cv-btn cv-btn--reset" (click)="resetFilters()">Reset Filters</button>
            </div>
          }
        </div>

        @if (totalPages() > 1) {
          <nav class="cv-pagination" aria-label="Card pagination">
            <button
              class="cv-page-btn"
              (click)="goToPage(currentPage() - 1)"
              [disabled]="currentPage() === 1"
              aria-label="Previous page"
            >&#x2190;</button>

            @for (p of pages(); track p) {
              @if (p === '...') {
                <span class="cv-page-ellipsis">&hellip;</span>
              } @else {
                <button
                  class="cv-page-btn"
                  [class.cv-page-btn--active]="p === currentPage()"
                  (click)="goToPage(p)"
                  [attr.aria-current]="p === currentPage() ? 'page' : null"
                  [attr.aria-label]="'Page ' + p"
                >{{ p }}</button>
              }
            }

            <button
              class="cv-page-btn"
              (click)="goToPage(currentPage() + 1)"
              [disabled]="currentPage() === totalPages()"
              aria-label="Next page"
            >&#x2192;</button>
          </nav>
        }
      </div>
    }

    @if (viewedCard(); as c) {
      <div class="cv-backdrop" (click)="closeCardDetail()" role="presentation">
        <div class="cv-modal" (click)="$event.stopPropagation()" role="dialog" aria-label="Card detail: {{ c.name }}">
          <button class="cv-modal-close" (click)="closeCardDetail()" aria-label="Close detail">&#x2715;</button>
          <div class="cv-modal-body">
            <div class="cv-modal-artwork">
              <app-holo-card [card]="c" [imgSrc]="c.imageLarge ?? c.imageSmall ?? null" [maxRotation]="12" [rarity]="c.rarity" />
            </div>
            <div class="cv-modal-info">
              <h2 class="cv-modal-name">{{ c.name }}</h2>
              <div class="cv-modal-meta">
                <span class="cv-badge cv-badge--{{ c.supertype.toLowerCase() }}">{{ c.supertype }}</span>
                @if (c.hp) {
                  <span class="cv-modal-hp"><span aria-hidden="true">&#x2764;&#xFE0F;</span> {{ c.hp }} HP</span>
                }
                @if (c.pokemonType) {
                  <span class="cv-badge cv-badge--type" [style.background]="energyColor(c.pokemonType)">{{ c.pokemonType }}</span>
                }
              </div>

              @if (c.attacks?.length) {
                <div class="cv-section">
                  <h3 class="cv-section-title">Attacks</h3>
                  <div class="cv-attack-list">
                    @for (atk of c.attacks; track atk.name) {
                      <div class="cv-attack">
                        <div class="cv-attack-header">
                          <span class="cv-attack-name">{{ atk.name }}</span>
                          <div class="cv-attack-cost">
                            @for (s of atk.cost; track s) {
                              <span class="cv-energy" [style.background]="energyColor(s)" [title]="s">{{ s[0] }}</span>
                            }
                          </div>
                        </div>
                        <div class="cv-attack-dmg">{{ atk.damage }}</div>
                        @if (atk.text) {
                          <p class="cv-attack-text">{{ atk.text }}</p>
                        }
                      </div>
                    }
                  </div>
                </div>
              }

              @if (c.weaknesses?.length || c.resistances?.length) {
                <div class="cv-section">
                  <h3 class="cv-section-title">Weakness &amp; Resistance</h3>
                  <div class="cv-wr-list">
                    @for (w of c.weaknesses; track w.type) {
                      <div class="cv-wr-item">
                        <span class="cv-wr-label">Weakness</span>
                        <span class="cv-wr-value">{{ w.type }} {{ w.value }}</span>
                      </div>
                    }
                    @for (r of c.resistances; track r.type) {
                      <div class="cv-wr-item">
                        <span class="cv-wr-label">Resistance</span>
                        <span class="cv-wr-value">{{ r.type }} {{ r.value }}</span>
                      </div>
                    }
                  </div>
                </div>
              }

              <div class="cv-modal-footer">
                <span class="cv-rarity" [style.background]="rarityColor(c.rarity)">{{ c.rarity }}</span>
                <span class="cv-card-id">{{ c.id }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .cv-root {
      display: flex;
      flex-direction: column;
      height: 100vh;
      background: linear-gradient(135deg, #0f0f0f 0%, #1a1a2e 50%, #0f0f0f 100%);
      color: #eee;
      font-family: 'Inter', 'Jost', system-ui, sans-serif;
      overflow: hidden;
    }
    .cv-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0.75rem 1.5rem;
      border-bottom: 1px solid rgba(200, 0, 223, 0.15);
      background: rgba(0,0,0,0.3);
      flex-shrink: 0;
    }
    .cv-title {
      margin: 0;
      font-size: 1.35rem;
      font-weight: 700;
      background: linear-gradient(135deg, #C800DF, #E60076);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      background-clip: text;
    }
    .cv-count {
      font-size: 0.85rem;
      opacity: 0.5;
      font-family: 'Overpass Mono', monospace;
    }
    .cv-btn {
      padding: 0.55rem 1rem;
      border: none;
      border-radius: 6px;
      font-size: 0.85rem;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.15s;
      min-height: 44px;
      font-family: inherit;
    }
    .cv-btn:focus-visible {
      outline: 2px solid #C800DF;
      outline-offset: 2px;
    }
    .cv-btn--back {
      background: transparent;
      color: #aaa;
    }
    .cv-btn--back:hover {
      color: white;
      background: rgba(255,255,255,0.08);
    }
    .cv-btn--reset {
      background: rgba(200, 0, 223, 0.2);
      color: #C800DF;
      border: 1px solid rgba(200, 0, 223, 0.3);
    }
    .cv-btn--reset:hover {
      background: rgba(200, 0, 223, 0.35);
    }

    .cv-controls {
      display: flex;
      gap: 1rem;
      padding: 1rem 1.5rem;
      align-items: center;
      flex-shrink: 0;
      flex-wrap: wrap;
    }
    .cv-search {
      flex: 1;
      min-width: 200px;
    }
    .cv-search-input {
      width: 100%;
      padding: 0.65rem 1rem;
      border: 1px solid rgba(255,255,255,0.1);
      border-radius: 8px;
      background: rgba(0,0,0,0.4);
      color: #eee;
      font-size: 0.9rem;
      font-family: inherit;
      outline: none;
      transition: border-color 0.15s;
      box-sizing: border-box;
    }
    .cv-search-input:focus {
      border-color: #C800DF;
    }
    .cv-search-input::placeholder {
      color: #666;
    }
    .cv-filters {
      display: flex;
      gap: 0.75rem;
    }
    .cv-select {
      padding: 0.55rem 0.75rem;
      border: 1px solid rgba(255,255,255,0.1);
      border-radius: 6px;
      background: rgba(0,0,0,0.4);
      color: #ccc;
      font-size: 0.85rem;
      font-family: inherit;
      outline: none;
      cursor: pointer;
      transition: border-color 0.15s;
    }
    .cv-select:focus {
      border-color: #C800DF;
    }

    .cv-grid {
      flex: 1;
      overflow-y: auto;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
      gap: 1rem;
      padding: 0.5rem 1.5rem 1.5rem;
      align-content: start;
    }
    .cv-card {
      position: relative;
      border-radius: 10px;
      overflow: hidden;
      cursor: pointer;
      transition: transform 0.2s, box-shadow 0.2s;
      border: 1px solid rgba(255,255,255,0.06);
      aspect-ratio: 2 / 3;
      display: flex;
      flex-direction: column;
    }
    .cv-card:hover {
      transform: translateY(-4px);
      box-shadow: 0 8px 24px rgba(0,0,0,0.4), 0 0 12px rgba(200,0,223,0.15);
    }
    .cv-card:focus-visible {
      outline: 2px solid #C800DF;
      outline-offset: 2px;
    }
    .cv-card-img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }
    .cv-card-placeholder {
      flex: 1;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    .cv-card-letter {
      font-size: 3rem;
      font-weight: 700;
      opacity: 0.15;
      color: white;
    }
    .cv-card-name-bar {
      position: absolute;
      bottom: 0;
      left: 0;
      right: 0;
      padding: 0.5rem;
      background: linear-gradient(transparent, rgba(0,0,0,0.85));
    }
    .cv-card-name {
      font-size: 0.78rem;
      font-weight: 600;
      color: white;
      text-shadow: 0 1px 3px rgba(0,0,0,0.8);
      display: block;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    .cv-empty {
      grid-column: 1 / -1;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 1rem;
      padding: 3rem;
      color: #888;
      text-align: center;
    }

    .cv-pagination {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.35rem;
      padding: 0.75rem 1.5rem;
      border-top: 1px solid rgba(255,255,255,0.06);
      flex-shrink: 0;
      flex-wrap: wrap;
    }
    .cv-page-btn {
      min-width: 36px;
      height: 36px;
      border: 1px solid rgba(255,255,255,0.1);
      border-radius: 6px;
      background: transparent;
      color: #aaa;
      font-size: 0.85rem;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.15s;
      font-family: inherit;
    }
    .cv-page-btn:hover:not(:disabled) {
      background: rgba(255,255,255,0.08);
      color: white;
      border-color: rgba(200,0,223,0.3);
    }
    .cv-page-btn--active {
      background: rgba(200,0,223,0.3);
      border-color: #C800DF;
      color: white;
    }
    .cv-page-btn:disabled {
      opacity: 0.3;
      cursor: default;
    }
    .cv-page-btn:focus-visible {
      outline: 2px solid #C800DF;
      outline-offset: 2px;
    }
    .cv-page-ellipsis {
      padding: 0 0.3rem;
      color: #666;
    }

    .cv-backdrop {
      position: fixed;
      inset: 0;
      background: rgba(0,0,0,0.75);
      z-index: 10000;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 1.5rem;
      backdrop-filter: blur(4px);
    }
    .cv-modal {
      max-width: 920px;
      width: 100%;
      max-height: 90vh;
      background: linear-gradient(145deg, #1a1a2e, #0f0f0f);
      border: 1px solid rgba(200, 0, 223, 0.2);
      border-radius: 14px;
      overflow: hidden;
      display: flex;
      flex-direction: column;
      box-shadow: 0 20px 60px rgba(0,0,0,0.6), 0 0 30px rgba(200,0,223,0.08);
    }
    .cv-modal-close {
      position: absolute;
      top: 0.75rem;
      right: 0.75rem;
      width: 36px;
      height: 36px;
      border-radius: 50%;
      border: none;
      background: rgba(0,0,0,0.5);
      color: #ccc;
      font-size: 1.1rem;
      cursor: pointer;
      z-index: 1;
      transition: all 0.15s;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    .cv-modal-close:hover {
      background: rgba(200,0,223,0.3);
      color: white;
    }
    .cv-modal-body {
      display: flex;
      gap: 1.5rem;
      padding: 1.5rem;
      overflow-y: auto;
    }
    .cv-modal-artwork {
      flex: 0 0 280px;
      display: flex;
      align-items: flex-start;
      justify-content: center;
    }
    .cv-modal-info {
      flex: 1;
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
      min-width: 0;
    }
    .cv-modal-name {
      margin: 0;
      font-size: 1.4rem;
      font-weight: 700;
      color: white;
    }
    .cv-modal-meta {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
    }
    .cv-badge {
      padding: 0.2rem 0.6rem;
      border-radius: 4px;
      font-size: 0.75rem;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.5px;
      color: white;
    }
    .cv-badge--pokemon {
      background: linear-gradient(135deg, #C800DF, #E60076);
    }
    .cv-badge--trainer {
      background: linear-gradient(135deg, #2196F3, #1565C0);
    }
    .cv-badge--energy {
      background: linear-gradient(135deg, #FF9800, #E65100);
    }
    .cv-badge--type {
      font-size: 0.7rem;
    }
    .cv-modal-hp {
      font-size: 0.95rem;
      font-weight: 700;
      color: #FF6B6B;
    }

    .cv-section-title {
      margin: 0 0 0.5rem;
      font-size: 0.95rem;
      font-weight: 700;
      color: #C800DF;
    }
    .cv-attack-list {
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
    }
    .cv-attack {
      padding: 0.75rem;
      background: rgba(255,255,255,0.03);
      border: 1px solid rgba(255,255,255,0.06);
      border-radius: 8px;
    }
    .cv-attack-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      margin-bottom: 0.3rem;
    }
    .cv-attack-name {
      font-size: 0.9rem;
      font-weight: 700;
    }
    .cv-attack-cost {
      display: flex;
      gap: 0.2rem;
    }
    .cv-energy {
      width: 20px;
      height: 20px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 0.55rem;
      font-weight: 700;
      color: white;
      text-shadow: 0 0 2px rgba(0,0,0,0.5);
    }
    .cv-attack-dmg {
      font-size: 1rem;
      font-weight: 700;
      color: #FFD700;
      margin-bottom: 0.3rem;
    }
    .cv-attack-text {
      font-size: 0.8rem;
      line-height: 1.5;
      opacity: 0.8;
      margin: 0;
      white-space: pre-wrap;
    }

    .cv-wr-list {
      display: flex;
      flex-wrap: wrap;
      gap: 0.75rem;
    }
    .cv-wr-item {
      display: flex;
      gap: 0.4rem;
      padding: 0.4rem 0.75rem;
      background: rgba(255,255,255,0.03);
      border-radius: 6px;
      font-size: 0.8rem;
    }
    .cv-wr-label {
      opacity: 0.5;
    }
    .cv-wr-value {
      font-weight: 600;
    }

    .cv-modal-footer {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding-top: 0.5rem;
      border-top: 1px solid rgba(255,255,255,0.06);
      margin-top: auto;
    }
    .cv-rarity {
      padding: 0.2rem 0.6rem;
      border-radius: 4px;
      font-size: 0.7rem;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.5px;
      color: white;
    }
    .cv-card-id {
      font-family: 'Overpass Mono', monospace;
      font-size: 0.75rem;
      opacity: 0.5;
    }

    @media (max-width: 768px) {
      .cv-header {
        padding: 0.5rem 1rem;
      }
      .cv-controls {
        padding: 0.75rem 1rem;
        flex-direction: column;
        align-items: stretch;
      }
      .cv-filters {
        flex-wrap: wrap;
      }
      .cv-grid {
        grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
        gap: 0.75rem;
        padding: 0.25rem 0.75rem 0.75rem;
      }
      .cv-modal-body {
        flex-direction: column;
        padding: 1rem;
      }
      .cv-modal-artwork {
        flex: 0 0 auto;
        max-width: 200px;
        align-self: center;
      }
      .cv-backdrop {
        padding: 0.5rem;
      }
      .cv-modal {
        max-height: 95vh;
      }
    }
  `],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardViewer implements OnInit {
  private readonly api = inject(ApiService);
  private readonly transition = inject(TransitionService);
  private readonly destroyRef = inject(DestroyRef);
  readonly energyColor = energyColor;

  readonly allCards = signal<Card[]>([]);
  readonly bySupertype = signal<Record<string, Card[]>>({ POKEMON: [], TRAINER: [], ENERGY: [] });
  readonly loading = signal(true);
  readonly searchQuery = signal('');
  readonly typeFilter = signal('ALL');
  readonly stageFilter = signal('ALL');
  readonly viewedCard = signal<Card | null>(null);
  readonly currentPage = signal(1);

  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  readonly filteredCards = computed(() => {
    const q = this.searchQuery().toLowerCase().trim();
    const type = this.typeFilter();
    const stage = this.stageFilter();
    const pool = type !== 'ALL' ? (this.bySupertype()[type] ?? []) : this.allCards();
    return pool.filter(c => {
      if (stage !== 'ALL' && c.supertype === 'POKEMON' && c.stage !== stage) return false;
      if (q && !c.nameLower.includes(q)) return false;
      return true;
    });
  });

  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.filteredCards().length / PAGE_SIZE)));

  readonly pagedCards = computed(() => {
    const page = this.currentPage();
    const start = (page - 1) * PAGE_SIZE;
    return this.filteredCards().slice(start, start + PAGE_SIZE);
  });

  /**
   * Devuelve un array de elementos para la paginación.
   * Cada elemento es un número de página o la cadena '...' para elipsis.
   * Esto simplifica el template y evita problemas de tipos en Angular.
   */
  readonly pages = computed((): (number | '...')[] => {
    const total = this.totalPages();
    const current = this.currentPage();
    const result: (number | '...')[] = [];

    // Siempre mostramos la primera página
    result.push(1);

    if (total <= 7) {
      // Si hay 7 o menos páginas, mostramos todas
      for (let i = 2; i <= total; i++) {
        result.push(i);
      }
      return result;
    }

    // Más de 7 páginas: usamos lógica con elipsis
    const left = Math.max(2, current - 1);
    const right = Math.min(total - 1, current + 1);

    if (left > 2) {
      result.push('...');
    }

    for (let i = left; i <= right; i++) {
      result.push(i);
    }

    if (right < total - 1) {
      result.push('...');
    }

    // Siempre mostramos la última página
    if (total > 1) {
      result.push(total);
    }

    return result;
  });

  ngOnInit(): void {
    this.destroyRef.onDestroy(() => {
      if (this.searchTimer) clearTimeout(this.searchTimer);
    });
    this.#loadCards();
  }

  #loadCards(): void {
    this.loading.set(true);
    this.api.getAllCardsMapped().subscribe({
      next: (cards) => {
        this.allCards.set(cards);
        const byType: Record<string, Card[]> = { POKEMON: [], TRAINER: [], ENERGY: [] };
        for (const c of cards) {
          byType[c.supertype]?.push(c);
        }
        this.bySupertype.set(byType);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  onSearchInput(value: string): void {
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.searchQuery.set(value);
      this.currentPage.set(1);
    }, 200);
  }

  onTypeFilter(value: string): void {
    this.typeFilter.set(value);
    if (value !== 'POKEMON') this.stageFilter.set('ALL');
    this.currentPage.set(1);
  }

  onStageFilter(value: string): void {
    this.stageFilter.set(value);
    this.currentPage.set(1);
  }

  resetFilters(): void {
    this.typeFilter.set('ALL');
    this.stageFilter.set('ALL');
    this.searchQuery.set('');
    this.currentPage.set(1);
    const input = document.querySelector<HTMLInputElement>('.cv-search-input');
    if (input) input.value = '';
  }

  goToPage(page: number): void {
    if (page < 1 || page > this.totalPages()) return;
    this.currentPage.set(page);
    // Opcional: scroll arriba en el grid
    document.querySelector('.cv-grid')?.scrollTo(0, 0);
  }

  openCardDetail(card: Card): void {
    this.viewedCard.set(card);
  }

  closeCardDetail(): void {
    this.viewedCard.set(null);
  }

  goBack(): void {
    this.transition.returnToMenu();
  }

  cardGradient(card: Card): string {
    switch (card.supertype) {
      case 'POKEMON': return 'linear-gradient(145deg, #1a1a2e, #2d1b3d, #1a1a2e)';
      case 'TRAINER': return 'linear-gradient(145deg, #0d1b2a, #1b2838, #0d1b2a)';
      case 'ENERGY':  return 'linear-gradient(145deg, #0a1929, #0d2b45, #0a1929)';
      default:        return 'linear-gradient(145deg, #1F2833, #0B0C10)';
    }
  }

  rarityColor(rarity?: string): string {
    const map: Record<string, string> = {
      'Common': 'linear-gradient(135deg, #888, #666)',
      'Uncommon': 'linear-gradient(135deg, #4ECDC4, #44A08D)',
      'Rare': 'linear-gradient(135deg, #45B7D1, #96CEB4)',
      'Rare Holo': 'linear-gradient(135deg, #C800DF, #0dbde9)',
      'Rare Holo V': 'linear-gradient(135deg, #FFD700, #C800DF)',
      'Rare Holo VMAX': 'linear-gradient(135deg, #FF6B6B, #C800DF)',
      'Rare Secret': 'linear-gradient(135deg, #FFD700, #E60076)',
      'Rare Rainbow': 'linear-gradient(135deg, #FF6B6B, #FFEB3B, #8BC34A, #4FC3F7, #C800DF)',
    };
    return map[rarity ?? ''] ?? 'linear-gradient(135deg, #888, #666)';
  }
}
