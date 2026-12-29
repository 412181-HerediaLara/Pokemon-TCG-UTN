import { ChangeDetectionStrategy, Component, computed, effect, ElementRef, inject, input, signal, ViewChild } from '@angular/core';
import { CombatLogEntry } from '../../types/gameboard.types';

@Component({
  selector: 'app-combat-log',
  standalone: true,
  templateUrl: './combat-log.html',
  styleUrl: './combat-log.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CombatLog {
  @ViewChild('scrollContainer') private readonly scrollContainer!: ElementRef<HTMLElement>;

  entries = input<CombatLogEntry[]>([]);

  readonly visibleEntries = computed(() => this.entries().slice(-50));

  constructor() {
    effect(() => {
      this.entries();
      requestAnimationFrame(() => this.scrollToBottom());
    });
  }

  private scrollToBottom(): void {
    const el = this.scrollContainer?.nativeElement;
    if (el) el.scrollTop = el.scrollHeight;
  }
}
