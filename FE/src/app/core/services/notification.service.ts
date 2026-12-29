import { Injectable, inject, signal } from '@angular/core';
import { AudioService } from '../../shared/services/audio.service';

export interface Notification {
  id: string;
  message: string;
  type: 'success' | 'error' | 'info';
  timestamp: number;
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly audio = inject(AudioService);
  readonly notifications = signal<Notification[]>([]);

  success(message: string): void {
    this.audio.play('select');
    this.add(message, 'success');
  }

  error(message: string): void {
    this.audio.play('error');
    this.add(message, 'error');
  }

  info(message: string): void {
    this.add(message, 'info');
  }

  dismiss(id: string): void {
    this.notifications.update(list => list.filter(n => n.id !== id));
  }

  private add(message: string, type: Notification['type']): void {
    const id = crypto.randomUUID();
    const notification: Notification = { id, message, type, timestamp: Date.now() };
    this.notifications.update(list => [...list, notification]);
    setTimeout(() => this.dismiss(id), 5000);
  }
}
