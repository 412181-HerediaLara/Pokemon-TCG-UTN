import { ChangeDetectionStrategy, Component, input, inject, signal } from '@angular/core';

import { MatchEntry, MatchHistoryData } from '../../shared/models/menu.models';
import { MatchService } from '../../shared/services/match.service';
import { StorageService } from '../../shared/services/storage.service';
import { PokeballLoader } from '../../shared/components/pokeball-loader/pokeball-loader';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-match-history',
  imports: [PokeballLoader, TranslatePipe],
  templateUrl: './match-history.html',
  styleUrl: './match-history.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchHistory {
  private readonly matchService = inject(MatchService);
  private readonly storage = inject(StorageService);

  readonly data = input<MatchHistoryData | null>(null);

  readonly matches = signal<MatchEntry[]>([]);
  readonly loading = signal(true);

  constructor() {
    const userId = this.storage.userId();
    if (userId) {
      const safetyTimer = setTimeout(() => this.loading.set(false), 15000);
      this.matchService.getByPlayerId(userId).subscribe({
        next: (m) => {
          clearTimeout(safetyTimer);
          this.matches.set(m);
          this.loading.set(false);
        },
        error: () => {
          clearTimeout(safetyTimer);
          this.loading.set(false);
        },
      });
    } else {
      this.loading.set(false);
    }
  }
}
