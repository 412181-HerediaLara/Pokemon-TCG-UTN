import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-basic-rules',
  templateUrl: './basic-rules.html',
  styleUrl: './basic-rules.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class BasicRulesComponent {
  expandedItem = signal<string | null>(null);

  toggleItem(id: string): void {
    this.expandedItem.update(current => current === id ? null : id);
  }
}
