import { ChangeDetectionStrategy, Component, effect, input, signal, OnDestroy } from '@angular/core';

export interface AttackAnimPayload {
  damage: number;
  ts: number;
}

@Component({
  selector: 'app-attack-animation',
  standalone: true,
  templateUrl: './attack-animation.html',
  styleUrl: './attack-animation.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AttackAnimation implements OnDestroy {
  payload = input<AttackAnimPayload | null>(null);

  visible = signal(false);
  damage = signal(0);

  private animTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    effect(() => {
      const p = this.payload();
      if (!p) return;
      this.damage.set(p.damage);
      this.visible.set(true);
      if (this.animTimeout) clearTimeout(this.animTimeout);
      this.animTimeout = setTimeout(() => {
        this.visible.set(false);
        this.animTimeout = null;
      }, 850);
    });
  }

  ngOnDestroy(): void {
    if (this.animTimeout) {
      clearTimeout(this.animTimeout);
      this.animTimeout = null;
    }
  }
}
