import { ChangeDetectionStrategy, Component, computed, signal, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { GameWsService } from '../../services/game-ws.service';
import { StorageService } from '../../../../shared/services/storage.service';
import { ChatMessage } from '../../types/gameboard.types';

@Component({
  selector: 'app-chat-panel',
  standalone: true,
  templateUrl: './chat-panel.html',
  styleUrl: './chat-panel.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe],
})
export class ChatPanel {
  readonly gameWs = inject(GameWsService);

  messages = this.gameWs.chatMessages;
  connected = this.gameWs.isConnected;
  collapsed = signal(false);
  inputText = signal('');

  private readonly myUserId = inject(StorageService).userId;

  isSelf(msg: ChatMessage): boolean {
    return msg.senderId === this.myUserId();
  }

  toggle(): void {
    this.collapsed.update(v => !v);
  }

  send(): void {
    const text = this.inputText().trim();
    if (!text) return;
    this.gameWs.sendChat(text);
    this.inputText.set('');
  }
}
