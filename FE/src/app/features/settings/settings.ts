import { ChangeDetectionStrategy, Component, input } from '@angular/core';

import { SettingsData } from '../../shared/models/menu.models';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-settings',
  imports: [TranslatePipe],
  templateUrl: './settings.html',
  styleUrl: './settings.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Settings {
  readonly data = input<SettingsData | null>(null);

  get settings(): SettingsData | null {
    return this.data();
  }
}
