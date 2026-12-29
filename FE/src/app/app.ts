import {ChangeDetectionStrategy, Component, inject} from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NotificationComponent } from './core/components/notification/notification.component';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { StorageService } from './shared/services/storage.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NotificationComponent, TranslatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class App {
  constructor() {
    const storage = inject(StorageService);
    const translate = inject(TranslateService);
    const saved = storage.currentLanguage();
    if (saved && saved !== 'en') {
      translate.use(saved);
    }
  }
}
