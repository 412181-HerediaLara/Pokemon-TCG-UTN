import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class CardTooltipService {
  readonly staticCardId = signal<string | null>(null);
  readonly position = signal<{ x: number; y: number }>({ x: 0, y: 0 });

  show(staticCardId: string, event: MouseEvent): void {
    this.staticCardId.set(staticCardId);
    this.position.set({ x: event.clientX + 14, y: event.clientY + 14 });
  }

  hide(): void {
    this.staticCardId.set(null);
  }

  move(event: MouseEvent): void {
    if (this.staticCardId()) {
      this.position.set({ x: event.clientX + 14, y: event.clientY + 14 });
    }
  }
}
