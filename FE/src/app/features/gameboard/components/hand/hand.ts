import { ChangeDetectionStrategy, Component, computed, DestroyRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActiveCardDTO, PlayAction, TurnPhase } from '../../types/gameboard.types';
import { ApiService } from '../../../../shared/services/api.service';
import { LazyImageComponent } from '../../../../shared/components/lazy-image/lazy-image';
import { CardDragDirective } from '../../directives/card-drag.directive';
import { DragDropService, CardDragPayload } from '../../services/drag-drop.service';
import { CardTooltipService } from '../../services/card-tooltip.service';

@Component({
  selector: 'app-hand',
  standalone: true,
  imports: [LazyImageComponent, CardDragDirective],
  templateUrl: './hand.html',
  styleUrl: './hand.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Hand {
  private readonly api = inject(ApiService);
  private readonly dragDrop = inject(DragDropService);
  private readonly tooltip = inject(CardTooltipService);
  private readonly destroyRef = inject(DestroyRef);

  cards = input<ActiveCardDTO[]>([]);
  isMyTurn = input(false);
  phase = input<TurnPhase>(TurnPhase.DRAW_CARD);
  benchIsFull = input(false);
  energyAttachedThisTurn = input(false);

  onPlayCard = output<{ instanceId: string; action: PlayAction; target?: string }>();

  private cardTypes = new Map<string, { supertype: string; stage?: string; effectType?: string }>();

  readonly playableCount = computed(() => {
    if (!this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION) return 0;
    return this.cards().length;
  });

  constructor() {
    this.api.getAllCardsMapped().pipe(
      takeUntilDestroyed(this.destroyRef),
    ).subscribe((cards) => {
      for (const card of cards) {
        this.cardTypes.set(card.id, { supertype: card.supertype, stage: card.stage, effectType: card.effectType });
      }
    });
  }

  canDrag(card: ActiveCardDTO): boolean {
    if (!this.isMyTurn()) return false;
    return this.phase() === TurnPhase.MAIN_ACTION;
  }

  isCardPlayable(card: ActiveCardDTO): boolean {
    if (!this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION) return false;
    const info = this.cardTypes.get(card.staticCardId);
    if (!info) return false;
    if (info.supertype === 'POKEMON' && (!info.stage || info.stage === 'Basic')) {
      return !this.benchIsFull();
    }
    if (info.supertype === 'ENERGY') {
      return !this.energyAttachedThisTurn();
    }
    return true;
  }

  getDragData(card: ActiveCardDTO): CardDragPayload {
    const info = this.cardTypes.get(card.staticCardId);
    let type: CardDragPayload['type'] = 'trainer';
    if (info) {
      if (info.supertype === 'POKEMON') {
        type = (!info.stage || info.stage === 'Basic') ? 'basic' : 'evolution';
      } else if (info.supertype === 'ENERGY') {
        type = 'energy';
      } else if (info.supertype === 'TRAINER' && info.effectType?.toLowerCase().includes('tool')) {
        type = 'tool';
      }
    }
    return { instanceId: card.instanceId, staticCardId: card.staticCardId, type };
  }

  onCardClick(card: ActiveCardDTO): void {
    if (!this.canDrag(card)) return;
    const action = this.resolveAction(card.staticCardId);
    if (!action || action === 'EVOLVE' || action === 'ATTACH_ENERGY') return;
    this.onPlayCard.emit({ instanceId: card.instanceId, action });
  }

  onCardHover(card: ActiveCardDTO, event: MouseEvent): void {
    this.tooltip.show(card.staticCardId, event);
  }

  getCardImage(staticCardId: string): string {
    const lastDash = staticCardId.lastIndexOf('-');
    if (lastDash === -1) return 'assets/card-back.png';
    const setId = staticCardId.substring(0, lastDash);
    const number = staticCardId.substring(lastDash + 1);
    return `https://images.pokemontcg.io/${setId}/${number}.png`;
  }

  onCardLeave(): void {
    this.tooltip.hide();
  }

  onCardMove(event: MouseEvent): void {
    this.tooltip.move(event);
  }

  private resolveAction(staticCardId: string): PlayAction | null {
    const info = this.cardTypes.get(staticCardId);
    if (!info) return null;
    switch (info.supertype) {
      case 'POKEMON': return (!info.stage || info.stage === 'Basic') ? 'PLAY_BASIC' : 'EVOLVE';
      case 'ENERGY': return 'ATTACH_ENERGY';
      case 'TRAINER': return 'TRAINER';
      default: return null;
    }
  }
}
