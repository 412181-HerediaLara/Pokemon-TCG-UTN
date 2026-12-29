import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal, OnInit } from '@angular/core';
import { ActiveCardDTO, TurnPhase } from '../../types/gameboard.types';
import { ApiService } from '../../../../shared/services/api.service';
import type { Card } from '../../../../shared/models/card.models';

@Component({
  selector: 'app-stadium-slot',
  standalone: true,
  templateUrl: './stadium-slot.html',
  styleUrl: './stadium-slot.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StadiumSlot implements OnInit {
  private readonly api = inject(ApiService);

  activeStadium = input<ActiveCardDTO | null>(null);
  isMyTurn = input(false);
  phase = input<TurnPhase | string>(TurnPhase.DRAW_CARD);

  onPlayStadium = output<{ instanceId: string }>();

  cardMap = signal<Map<string, Card>>(new Map());

  isReplacing = signal(false);
  private prevStadiumInstanceId: string | null = null;
  private replaceTimeout: ReturnType<typeof setTimeout> | null = null;

  ngOnInit(): void {
    this.api.getAllCards().subscribe(cards => {
      const map = new Map<string, Card>();
      for (const card of cards) {
        map.set(card.id, ApiService.apiCardToCard(card));
      }
      this.cardMap.set(map);
    });
  }

  getCardName(staticCardId: string): string {
    return this.cardMap().get(staticCardId)?.name ?? '—';
  }

  isDropActive = computed(() => this.isMyTurn() && this.phase() === TurnPhase.MAIN_ACTION);
}
