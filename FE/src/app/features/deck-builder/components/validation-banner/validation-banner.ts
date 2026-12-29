import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

export interface ValidationMessage {
  msg: string;
  valid: boolean;
}

@Component({
  selector: 'app-validation-banner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe],
  host: {
    'class': 'block',
  },
  templateUrl: './validation-banner.html',
})
export class ValidationBanner {
  readonly messages = input<ValidationMessage[]>([]);

  hasErrors() {
    return this.messages().some(m => !m.valid);
  }
}
