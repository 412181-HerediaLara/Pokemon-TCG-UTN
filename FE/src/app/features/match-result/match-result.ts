import { ChangeDetectionStrategy, Component, input } from '@angular/core';

import { MatchResultData } from '../../shared/models/menu.models';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-match-result',
  imports: [TranslatePipe],
  templateUrl: './match-result.html',
  styleUrl: './match-result.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MatchResult {
  readonly data = input<MatchResultData | null>(null);

  get result(): MatchResultData | null {
    return this.data();
  }
}
