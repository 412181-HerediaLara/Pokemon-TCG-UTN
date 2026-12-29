import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';

import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-notification',
  imports: [],
  template: `
    <div class="notification-container" [attr.aria-live]="hasErrors() ? 'assertive' : 'polite'">
      @for (n of notificationService.notifications(); track n.id) {
        <div
          class="notification"
          [class.notification--success]="n.type === 'success'"
          [class.notification--error]="n.type === 'error'"
          [class.notification--info]="n.type === 'info'"
          role="alert"
        >
          <span class="notification__message">{{ n.message }}</span>
          <button class="notification__dismiss" (click)="notificationService.dismiss(n.id)" aria-label="Dismiss notification">&times;</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .notification-container {
      position: fixed;
      top: 12px;
      right: 12px;
      z-index: 10000;
      display: flex;
      flex-direction: column;
      gap: 8px;
      max-width: 400px;
    }
    .notification {
      display: flex;
      align-items: flex-start;
      gap: 8px;
      padding: 12px 16px;
      border-radius: 6px;
      font-size: 13px;
      font-family: Inconsolata, monospace;
      box-shadow: 0 4px 12px rgba(0,0,0,0.3);
      animation: notifyIn 0.25s ease-out;
    }
    @keyframes notifyIn {
      from { opacity: 0; transform: translateX(100%); }
      to { opacity: 1; transform: translateX(0); }
    }
    .notification--success {
      background: #1b5e20;
      color: #a5d6a7;
      border: 1px solid #2e7d32;
    }
    .notification--error {
      background: #b71c1c;
      color: #ef9a9a;
      border: 1px solid #c62828;
    }
    .notification--info {
      background: #0d47a1;
      color: #90caf9;
      border: 1px solid #1565c0;
    }
    .notification__message {
      flex: 1;
      line-height: 1.4;
    }
    .notification__dismiss {
      background: none;
      border: none;
      color: inherit;
      font-size: 18px;
      cursor: pointer;
      padding: 0 4px;
      opacity: 0.7;
      line-height: 1;
    }
    .notification__dismiss:hover { opacity: 1; }
  `],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotificationComponent {
  readonly notificationService = inject(NotificationService);

  readonly hasErrors = computed(() =>
    this.notificationService.notifications().some(n => n.type === 'error'),
  );
}
