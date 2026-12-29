import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal, OnInit } from '@angular/core';
import { PlayerStateDTO, ActiveCardDTO, CardState } from '../../types/gameboard.types';
import { ApiService } from '../../../../shared/services/api.service';
import { CardTooltipService } from '../../services/card-tooltip.service';
import { LazyImageComponent } from '../../../../shared/components/lazy-image/lazy-image';
import type { Card } from '../../../../shared/models/card.models';

@Component({
  selector: 'app-player-field',
  standalone: true,
  imports: [LazyImageComponent],
  templateUrl: './player-field.html',
  styleUrl: './player-field.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlayerField implements OnInit {
  private readonly api = inject(ApiService);
  private readonly tooltip = inject(CardTooltipService);
  protected readonly CardState = CardState;

  state = input<PlayerStateDTO | null>(null);
  isMyTurn = input(false);

  onDropBasic = output<{ benchSlotIndex: number; cardInstanceId: string }>();
  onAttachEnergy = output<{ pokemonInstanceId: string; energyInstanceId: string }>();
  onEvolve = output<{ pokemonInstanceId: string; evolutionInstanceId: string }>();
  onRetreat = output<{ benchSlotIndex: number }>();
  onAttack = output<{ attackIndex: number }>();
  onPlayTrainer = output<{ instanceId: string }>();
  onPlayTool = output<{ pokemonInstanceId: string; toolInstanceId: string }>();

  cardMap = signal<Map<string, Card>>(new Map());
  loadingCards = signal(true);

  ngOnInit(): void {
    this.api.getAllCardsMapped().subscribe({
      next: (cards) => {
        const map = new Map<string, Card>();
        for (const card of cards) {
          map.set(card.id, card);
        }
        this.cardMap.set(map);
        this.loadingCards.set(false);
      },
      error: () => this.loadingCards.set(false),
    });
  }

  deckCount = computed(() => this.state()?.deckCardIds?.length ?? 0);
  prizeCount = computed(() => this.state()?.prizeCardIds?.length ?? 0);
  discardTopId = computed(() => {
    const discard = this.state()?.discardPile;
    return discard && discard.length > 0 ? discard[discard.length - 1] : null;
  });

  benchSlots = computed(() => {
    const bench = this.state()?.bench ?? [];
    return Array.from({ length: 5 }, (_, i) => bench[i] ?? null);
  });

  benchSlotsWithIndex = computed(() => {
    const slots = this.benchSlots();
    return slots.map((slot, idx) => ({ slot, index: idx }));
  });

  private getCardDetails(staticCardId: string): Card | undefined {
    return this.cardMap().get(staticCardId);
  }

  getMaxHp(staticCardId: string): number {
    const card = this.getCardDetails(staticCardId);
    return card?.hp ?? 100;
  }

  currentHp(card: ActiveCardDTO | null): number {
    if (!card) return 0;
    const maxHp = this.getMaxHp(card.staticCardId);
    return Math.max(0, maxHp - card.damageCounters * 10);
  }

  getHpPercent(card: ActiveCardDTO | null): number {
    if (!card) return 0;
    const maxHp = this.getMaxHp(card.staticCardId);
    const current = this.currentHp(card);
    return Math.max(0, Math.min(100, (current / maxHp) * 100));
  }

  getCardName(staticCardId: string): string {
    const card = this.getCardDetails(staticCardId);
    return card?.name ?? staticCardId;
  }

  getCardImage(staticCardId: string): string | undefined {
    const card = this.getCardDetails(staticCardId);
    return card?.imageSmall;
  }

  getStatusClass(card: ActiveCardDTO | null): string {
    if (!card) return '';
    const conditions = card.statusConditions;
    if (!conditions || conditions.length === 0) return '';
    if (conditions.includes(CardState.ASLEEP)) return 'status-asleep';
    if (conditions.includes(CardState.CONFUSED)) return 'status-confused';
    if (conditions.includes(CardState.PARALYZED)) return 'status-paralyzed';
    if (conditions.includes(CardState.BURNED)) return 'status-burned';
    if (conditions.includes(CardState.POISONED)) return 'status-poisoned';
    return '';
  }

  range(n: number): number[] {
    return Array.from({ length: n }, (_, i) => i);
  }

  selectedRetreatTarget = 0;
  onRetreatSelect(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.selectedRetreatTarget = parseInt(select.value, 10);
  }

  emitRetreat(): void {
    if (!this.isMyTurn()) return;
    this.onRetreat.emit({ benchSlotIndex: this.selectedRetreatTarget });
  }

  attack(index: number): void {
    if (!this.isMyTurn()) return;
    this.onAttack.emit({ attackIndex: index });
  }

  useAbility(instanceId: string): void {
    if (!this.isMyTurn()) return;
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
