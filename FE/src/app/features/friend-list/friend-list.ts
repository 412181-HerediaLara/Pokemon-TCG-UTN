import { ChangeDetectionStrategy, Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { LowerCasePipe } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { FriendService, FriendDTO, FriendRequestDTO, PublicProfileDTO } from '../../shared/services/friend.service';
import { ApiService } from '../../shared/services/api.service';
import { StorageService } from '../../shared/services/storage.service';
import { GameMenuService } from '../pokedex/services/game-menu.service';
import { PokeballLoader } from '../../shared/components/pokeball-loader/pokeball-loader';

@Component({
  selector: 'app-friend-list',
  imports: [PokeballLoader, TranslatePipe, LowerCasePipe],
  templateUrl: './friend-list.html',
  styleUrl: './friend-list.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FriendList implements OnInit, OnDestroy {
  private readonly friendService = inject(FriendService);
  private readonly api = inject(ApiService);
  private readonly storage = inject(StorageService);
  private readonly menu = inject(GameMenuService);

  readonly activeTab = signal<'friends' | 'requests'>('friends');
  readonly loading = signal(true);
  readonly friends = signal<FriendDTO[]>([]);
  readonly requests = signal<FriendRequestDTO[]>([]);
  readonly searchQuery = signal('');

  readonly showAddFriend = signal(false);
  readonly addUsername = signal('');
  readonly addLoading = signal(false);
  readonly addError = signal('');
  readonly addSuccess = signal('');

  readonly viewingProfile = signal<PublicProfileDTO | null>(null);
  readonly profileLoading = signal(false);

  readonly inviteGameId = signal<string | null>(null);
  readonly inviteMatchCode = signal<string | null>(null);
  readonly inviteFriendName = signal('');

  private heartbeatTimer: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.loadAll();
    this.startHeartbeat();
  }

  ngOnDestroy(): void {
    if (this.heartbeatTimer) clearInterval(this.heartbeatTimer);
  }

  private startHeartbeat(): void {
    this.friendService.heartbeat().subscribe();
    this.heartbeatTimer = setInterval(() => {
      this.friendService.heartbeat().subscribe();
    }, 60000);
  }

  loadAll(): void {
    this.loading.set(true);
    let friendsDone = false;
    let requestsDone = false;

    const checkDone = () => {
      if (friendsDone && requestsDone) this.loading.set(false);
    };

    this.friendService.getFriends().subscribe({
      next: (f) => { this.friends.set(f); friendsDone = true; checkDone(); },
      error: () => { friendsDone = true; checkDone(); },
    });

    this.friendService.getIncomingRequests().subscribe({
      next: (r) => { this.requests.set(r); requestsDone = true; checkDone(); },
      error: () => { requestsDone = true; checkDone(); },
    });
  }

  get filteredFriends(): FriendDTO[] {
    const q = this.searchQuery().toLowerCase();
    if (!q) return this.friends();
    return this.friends().filter(f => f.username.toLowerCase().includes(q));
  }

  setTab(tab: 'friends' | 'requests'): void {
    this.activeTab.set(tab);
  }

  toggleAddFriend(): void {
    this.showAddFriend.update(v => !v);
    this.addUsername.set('');
    this.addError.set('');
    this.addSuccess.set('');
  }

  sendFriendRequest(): void {
    const username = this.addUsername().trim();
    if (!username) return;
    this.addLoading.set(true);
    this.addError.set('');
    this.addSuccess.set('');

    this.friendService.sendRequest(username).subscribe({
      next: (res) => {
        this.addLoading.set(false);
        if (res.error) {
          this.addError.set(res.error);
        } else {
          this.addSuccess.set('friendList.requestSent');
          this.addUsername.set('');
          setTimeout(() => this.showAddFriend.set(false), 1500);
        }
      },
      error: (err) => {
        this.addLoading.set(false);
        this.addError.set(err?.error?.error || 'friendList.errorSending');
      },
    });
  }

  acceptRequest(requestId: string): void {
    this.friendService.acceptRequest(requestId).subscribe({
      next: () => this.loadAll(),
    });
  }

  declineRequest(requestId: string): void {
    this.friendService.declineRequest(requestId).subscribe({
      next: () => this.requests.update(r => r.filter(req => req.requestId !== requestId)),
    });
  }

  removeFriend(friendshipId: string): void {
    this.friendService.removeFriend(friendshipId).subscribe({
      next: () => this.friends.update(f => f.filter(fr => fr.friendshipId !== friendshipId)),
    });
  }

  viewProfile(userId: string): void {
    this.profileLoading.set(true);
    this.viewingProfile.set(null);
    this.friendService.getPublicProfile(userId).subscribe({
      next: (p) => { this.viewingProfile.set(p); this.profileLoading.set(false); },
      error: () => this.profileLoading.set(false),
    });
  }

  closeProfile(): void {
    this.viewingProfile.set(null);
  }

  inviteToGame(friend: FriendDTO): void {
    const userId = this.storage.userId();
    this.inviteFriendName.set(friend.username);
    this.api.createGame(userId).subscribe({
      next: (res: any) => {
        this.inviteGameId.set(res.gameId);
        if (res.matchCode) {
          this.inviteMatchCode.set(res.matchCode);
        } else {
          this.api.getGame(res.gameId).subscribe({
            next: (game: any) => { if (game.matchCode) this.inviteMatchCode.set(game.matchCode); },
          });
        }
        this.menu.openGameWaiting(res.gameId);
      },
    });
  }

  closeInvite(): void {
    this.inviteGameId.set(null);
    this.inviteMatchCode.set(null);
  }

  updateSearch(value: string): void {
    this.searchQuery.set(value);
  }

  updateAddUsername(value: string): void {
    this.addUsername.set(value);
  }
}
