import {ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal, DestroyRef} from '@angular/core';

import type { Card } from '../../../../shared/models/card.models';
import {AudioService} from '../../../../shared/services/audio.service';
import { TranslatePipe } from '@ngx-translate/core';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-card-explorer',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe],
  host: { 'class': 'block' },
  templateUrl: './card-explorer.html',
})
export class CardExplorer {
  readonly filteredCards = input<Card[]>([]);
  readonly copies = input<Record<string, number>>({});
  readonly searchQuery = input('');
  readonly typeFilter = input('ALL');
  readonly stageFilter = input('ALL');
  private readonly audio = inject(AudioService);

  readonly searchChange = output<string>();
  readonly typeFilterChange = output<string>();
  readonly stageFilterChange = output<string>();
  readonly addCard = output<Card>();
  readonly removeCard = output<Card>();
  readonly viewCard = output<Card>();

  readonly currentPage = signal(1);
  readonly pageSize = PAGE_SIZE;

  private searchTimer: ReturnType<typeof setTimeout> | null = null;
  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    this.destroyRef.onDestroy(() => {
      if (this.searchTimer) clearTimeout(this.searchTimer);
    });
  }

  onSearchInput(value: string): void {
    if (this.searchTimer) clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => this.searchChange.emit(value), 200);
  }

  private readonly _resetPage = effect(() => {
    this.filteredCards();
    this.currentPage.set(1);
  });

  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.filteredCards().length / PAGE_SIZE)));

  readonly pagedCards = computed(() => {
    const page = this.currentPage();
    const start = (page - 1) * PAGE_SIZE;
    return this.filteredCards().slice(start, start + PAGE_SIZE);
  });

  readonly pageNumbers = computed(() => {
    const total = this.totalPages();
    const current = this.currentPage();
    const pages: (number | '…')[] = [];

    if (total <= 7) {
      for (let i = 1; i <= total; i++) pages.push(i);
      return pages;
    }

    pages.push(1);
    if (current > 3) pages.push('…');
    for (let i = Math.max(2, current - 1); i <= Math.min(total - 1, current + 1); i++) pages.push(i);
    if (current < total - 2) pages.push('…');
    pages.push(total);
    return pages;
  });

  goToPage(page: number): void {
    if (page < 1 || page > this.totalPages()) return;
    this.currentPage.set(page);
    this.audio.playSound('buttonDeck.mp3', 0.7)
  }

  readonly typeOptions = [
    { value: 'ALL',     label: 'ALL TYPES',  color: '#6B7280' },
    { value: 'POKEMON', label: 'POKÉMON',    color: '#EF5350' },
    { value: 'TRAINER', label: 'TRAINER',    color: '#66FCF1' },
    { value: 'ENERGY',  label: 'ENERGY',     color: '#42A5F5' },
  ];

  readonly stageOptions = [
    { value: 'ALL',     label: 'ALL STAGES' },
    { value: 'BASIC',   label: 'BASIC' },
    { value: 'STAGE_1', label: 'STAGE 1' },
    { value: 'STAGE_2', label: 'STAGE 2' },
  ];

  typeLabel(value: string): string {
    return this.typeOptions.find(o => o.value === value)?.label ?? 'ALL TYPES';
  }

  typeColor(value: string): string {
    return this.typeOptions.find(o => o.value === value)?.color ?? '#6B7280';
  }

  stageLabel(value: string): string {
    return this.stageOptions.find(o => o.value === value)?.label ?? 'ALL STAGES';
  }

  cardGradient(card: Card): string {
    switch (card.supertype) {
      case 'POKEMON': return 'linear-gradient(145deg, #1a1a2e, #2d1b3d, #1a1a2e)';
      case 'TRAINER': return 'linear-gradient(145deg, #0d1b2a, #1b2838, #0d1b2a)';
      case 'ENERGY':  return 'linear-gradient(145deg, #0a1929, #0d2b45, #0a1929)';
      default:        return 'linear-gradient(145deg, #1F2833, #0B0C10)';
    }
  }

  getCopyCount(cardId: string): number {
    return this.copies()[cardId] ?? 0;
  }

  private static readonly BASIC_ENERGY_NAMES = new Set([
    'fire energy', 'water energy', 'grass energy', 'lightning energy',
    'psychic energy', 'fighting energy', 'metal energy', 'darkness energy',
    'dark energy', 'fairy energy', 'electric energy',
  ]);
  private static readonly BASIC_ENERGY_TYPES = new Set([
    'WATER', 'FIRE', 'GRASS', 'LIGHTNING', 'ELECTRIC',
    'PSYCHIC', 'FIGHTING', 'METAL', 'DARK', 'FAIRY',
  ]);

  isBasicEnergy(card: Card): boolean {
    if (card.supertype !== 'ENERGY') return false;
    if (card.energyType && CardExplorer.BASIC_ENERGY_TYPES.has(card.energyType.toUpperCase())) return true;
    return CardExplorer.BASIC_ENERGY_NAMES.has(card.name.toLowerCase());
  }

  supertypeColor(supertype: string): string {
    switch (supertype) {
      case 'POKEMON': return '#EF5350';
      case 'TRAINER': return '#66FCF1';
      case 'ENERGY':  return '#42A5F5';
      default:        return '#6B7280';
    }
  }
}
