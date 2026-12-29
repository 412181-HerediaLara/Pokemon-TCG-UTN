import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { CardTooltipService } from '../../services/card-tooltip.service';

@Component({
  selector: 'app-card-tooltip',
  standalone: true,
  templateUrl: './card-tooltip.html',
  styleUrl: './card-tooltip.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardTooltip {
  private readonly tooltipService = inject(CardTooltipService);

  readonly staticCardId = this.tooltipService.staticCardId;
  readonly position = this.tooltipService.position;
  readonly visible = computed(() => !!this.staticCardId());

  getCardImage(staticCardId: string): string {
    const lastDash = staticCardId.lastIndexOf('-');
    const setId = staticCardId.substring(0, lastDash);
    const number = staticCardId.substring(lastDash + 1);
    return `https://images.pokemontcg.io/${setId}/${number}.png`;
  }
}
