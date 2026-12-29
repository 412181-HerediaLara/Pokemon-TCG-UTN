import { ChangeDetectionStrategy, Component, input, computed, signal, OnDestroy } from '@angular/core';
import { TurnPhase } from '../../types/gameboard.types';

@Component({
  selector: 'app-turn-indicator',
  standalone: true,
  templateUrl: './turn-indicator.html',
  styleUrl: './turn-indicator.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TurnIndicator implements OnDestroy {
  turnPlayerId = input('');
  myPlayerId = input('');
  turnPhase = input<TurnPhase>(TurnPhase.DRAW_CARD);
  expiresAt = input<string | undefined>(undefined);
  totalTurnTime = input(60);
  turnNumber = input(0);

  isMyTurn = computed(() => this.turnPlayerId() === this.myPlayerId());

  phaseLabel = computed(() => {
    const labels: Record<TurnPhase, string> = {
      [TurnPhase.DRAW_CARD]: 'Draw',
      [TurnPhase.MAIN_ACTION]: 'Main',
      [TurnPhase.ATTACK_EXECUTION]: 'Attack',
      [TurnPhase.BETWEEN_TURNS]: 'Waiting',
    };
    return labels[this.turnPhase()] ?? '';
  });

  private timeNow = signal<number>(Date.now());
  private timerInterval: ReturnType<typeof setInterval> | null = null;

  showTimer = computed(() => !!this.expiresAt());

  percentRemaining = computed(() => {
    const exp = this.expiresAt();
    if (!exp) return 100;
    const end = new Date(exp).getTime();
    const now = this.timeNow();
    const total = this.totalTurnTime() * 1000;
    const remaining = Math.max(0, end - now);
    return Math.min(100, (remaining / total) * 100);
  });

  timeRemaining = computed(() => {
    const exp = this.expiresAt();
    if (!exp) return 0;
    const end = new Date(exp).getTime();
    const now = this.timeNow();
    return Math.max(0, Math.ceil((end - now) / 1000));
  });

  isUrgent = computed(() => this.timeRemaining() <= 10);

  timerColorClass = computed(() => {
    const pct = this.percentRemaining();
    if (pct > 50) return 'ti-timer-ok';
    if (pct > 20) return 'ti-timer-warn';
    return 'ti-timer-danger';
  });

  constructor() {
    this.timerInterval = setInterval(() => {
      this.timeNow.set(Date.now());
    }, 1000);
  }

  ngOnDestroy(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
  }
}
