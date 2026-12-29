import { ChangeDetectionStrategy, Component, computed, inject, input, signal, OnInit } from '@angular/core';
import { PlayerStateDTO, ActiveCardDTO, CardState } from '../../types/gameboard.types';
import { ApiService } from '../../../../shared/services/api.service';
import { CardTooltipService } from '../../services/card-tooltip.service';
import type { Card } from '../../../../shared/models/card.models';

@Component({
  selector: 'app-opponent-field',
  standalone: true,
  templateUrl: './opponent-field.html',
  styleUrl: './opponent-field.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OpponentField implements OnInit {
  private readonly api = inject(ApiService);
  private readonly tooltip = inject(CardTooltipService);
  protected readonly CardState = CardState;

  state = input<PlayerStateDTO | null>(null);
  isMyTurn = input(false);

  cardMap = signal<Map<string, Card>>(new Map());

  ngOnInit(): void {
    this.api.getAllCardsMapped().subscribe({
      next: (cards) => {
        const map = new Map<string, Card>();
        for (const c of cards) {
          map.set(c.id, c);
        }
        this.cardMap.set(map);
      },
    });
  }

  deckCount = computed(() => this.state()?.deckCardIds?.length ?? 0);
  prizeCount = computed(() => this.state()?.prizeCardIds?.length ?? 0);
  handCount = computed(() => this.state()?.hand?.length ?? 0);

  discardTop = computed(() => {
    const pile = this.state()?.discardPile ?? [];
    return pile.length > 0 ? pile[pile.length - 1] : null;
  });

  activePokemon = computed(() => this.state()?.activePokemon ?? null);

  benchSlots = computed(() => {
    const bench = this.state()?.bench ?? [];
    return Array.from({ length: 5 }, (_, index) => ({ index, pokemon: bench[index] ?? null }));
  });

  getCardName(staticCardId: string): string {
    return this.cardMap().get(staticCardId)?.name ?? staticCardId;
  }

  getMaxHp(staticCardId: string): number {
    return this.cardMap().get(staticCardId)?.hp ?? 100;
  }

  getCurrentHp(card: ActiveCardDTO | null): number {
    if (!card) return 0;
    const max = this.getMaxHp(card.staticCardId);
    return Math.max(0, max - (card.damageCounters ?? 0) * 10);
  }

  getHpPercent(card: ActiveCardDTO | null): number {
    if (!card) return 0;
    const max = this.getMaxHp(card.staticCardId);
    const current = this.getCurrentHp(card);
    return Math.max(0, Math.min(100, (current / max) * 100));
  }

  getStatusClass(card: ActiveCardDTO | null): string {
    if (!card) return '';
    const conditions = card.statusConditions;
    if (!conditions || conditions.length === 0) return '';
    if (conditions.includes(CardState.ASLEEP)) return 'status-asleep';
    if (conditions.includes(CardState.CONFUSED)) return 'status-confused';
    if (conditions.includes(CardState.PARALYZED)) return 'status-paralyzed';
    return '';
  }

  hasStatus(card: ActiveCardDTO | null, status: CardState): boolean {
    return card?.statusConditions?.includes(status) ?? false;
  }

  onCardHover(staticCardId: string, event: MouseEvent): void {
    this.tooltip.show(staticCardId, event);
  }

  onCardLeave(): void {
    this.tooltip.hide();
  }

  onCardMove(event: MouseEvent): void {
    this.tooltip.move(event);
  }
}
