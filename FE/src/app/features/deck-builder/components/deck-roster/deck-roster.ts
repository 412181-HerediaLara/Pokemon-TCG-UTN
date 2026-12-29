import { ChangeDetectionStrategy, Component, input, output, computed } from '@angular/core';

import type { Card } from '../../../../shared/models/card.models';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-deck-roster',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe],
  host: { 'class': 'block h-full' },  // h-full para que herede la altura del padre
  templateUrl: './deck-roster.html',
})
export class DeckRoster {
  readonly selectedCards = input<Card[]>([]);
  readonly copies = input<Record<string, number>>({});

  readonly removeCard = output<Card>();

  getCopyCount(cardId: string): number {
    return this.copies()[cardId] ?? 0;
  }

  readonly uniqueCards = computed(() => {
    const seen = new Set<string>();
    return this.selectedCards().filter(c => {
      if (seen.has(c.id)) return false;
      seen.add(c.id);
      return true;
    });
  });
}
