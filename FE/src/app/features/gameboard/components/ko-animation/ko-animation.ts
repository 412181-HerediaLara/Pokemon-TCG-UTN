import { ChangeDetectionStrategy, Component, effect, input, signal, OnDestroy } from '@angular/core';

export interface KoAnimPayload {
  ts: number;
}

@Component({
  selector: 'app-ko-animation',
  standalone: true,
  templateUrl: './ko-animation.html',
  styleUrl: './ko-animation.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class KoAnimation implements OnDestroy {
  payload = input<KoAnimPayload | null>(null);

  visible = signal(false);

  private animTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    effect(() => {
      const p = this.payload();
      if (!p) return;
      this.visible.set(true);
      if (this.animTimeout) clearTimeout(this.animTimeout);
      this.animTimeout = setTimeout(() => {
        this.visible.set(false);
        this.animTimeout = null;
      }, 1100);
    });
  }

  ngOnDestroy(): void {
    if (this.animTimeout) {
      clearTimeout(this.animTimeout);
      this.animTimeout = null;
    }
  }
}
