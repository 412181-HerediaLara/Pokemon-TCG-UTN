import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface FriendDTO {
  friendshipId: string;
  userId: string;
  username: string;
  avatarUrl: string;
  rank: string;
  rankIcon: string;
  online: boolean;
}

export interface FriendRequestDTO {
  requestId: string;
  fromUserId: string;
  fromUsername: string;
  fromAvatarUrl: string;
  createdAt: string;
}

export interface PublicProfileDTO {
  userId: string;
  username: string;
  avatarUrl: string;
  rank: string;
  rankIcon: string;
  totalGames: number;
  wins: number;
  losses: number;
  winRate: number;
  online: boolean;
}

@Injectable({ providedIn: 'root' })
export class FriendService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/friends';

  getFriends(): Observable<FriendDTO[]> {
    return this.http.get<FriendDTO[]>(this.baseUrl);
  }

  getIncomingRequests(): Observable<FriendRequestDTO[]> {
    return this.http.get<FriendRequestDTO[]>(`${this.baseUrl}/requests`);
  }

  sendRequest(username: string): Observable<{ message?: string; error?: string }> {
    return this.http.post<{ message?: string; error?: string }>(`${this.baseUrl}/request`, { username });
  }

  acceptRequest(requestId: string): Observable<{ message?: string }> {
    return this.http.post<{ message?: string }>(`${this.baseUrl}/${requestId}/accept`, {});
  }

  declineRequest(requestId: string): Observable<{ message?: string }> {
    return this.http.post<{ message?: string }>(`${this.baseUrl}/${requestId}/decline`, {});
  }

  removeFriend(friendshipId: string): Observable<{ message?: string }> {
    return this.http.delete<{ message?: string }>(`${this.baseUrl}/${friendshipId}`);
  }

  getPublicProfile(userId: string): Observable<PublicProfileDTO> {
    return this.http.get<PublicProfileDTO>(`${this.baseUrl}/users/${userId}/public-profile`);
  }

  heartbeat(): Observable<void> {
    return this.http.post<void>('/api/users/heartbeat', {});
  }
}
