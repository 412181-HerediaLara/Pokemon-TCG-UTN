import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-battle-damage',
  templateUrl: './battle-damage.html',
  styleUrl: './battle-damage.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BattleDamageComponent {
  expandedItem = signal<string | null>(null);

  toggleItem(id: string): void {
    this.expandedItem.update(current => current === id ? null : id);
  }
}
