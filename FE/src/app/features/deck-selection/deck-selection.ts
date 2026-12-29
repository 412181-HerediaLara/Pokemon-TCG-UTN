import { LowerCasePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, input, signal, computed, inject } from '@angular/core';
import { TransitionService } from '../../shared/services/transition.service';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-deck-selection',
  imports: [LowerCasePipe, TranslatePipe],
  templateUrl: './deck-selection.html',
  styleUrl: './deck-selection.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DeckSelection {
  private readonly transitionSvc = inject(TransitionService);

  readonly data = input<unknown>({ decks: [] });
  readonly selectedId = signal<string | null>(null);

  readonly decks = computed(() =>
    (this.data() as { decks: { id: string; name: string; cardCount: number; isActive: boolean; energyDistribution: { type: string; percentage: number }[] }[] }).decks ?? []
  );

  select(id: string): void {
    this.selectedId.set(this.selectedId() === id ? null : id);
  }

  getEnergyClass(type: string): string {
    return `energy-${type.toLowerCase()}`;
  }

  getSelectedName(): string {
    const deck = this.decks().find((d) => d.id === this.selectedId());
    return deck?.name ?? '';
  }

  createNewDeck(): void {
    this.transitionSvc.navigateWithTransition('/deck-builder');
  }
}
