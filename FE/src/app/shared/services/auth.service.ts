import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, firstValueFrom, catchError, of } from 'rxjs';
import { StorageService } from './storage.service';

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: {
    userId: string;
    username: string;
    imgUrl: string;
    active: boolean;
    creationDate: string;
    role: string;
  };
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storage = inject(StorageService);
  private readonly baseUrl = '/api/auth';

  async init(): Promise<void> {
    if (!this.storage.isAuthenticated()) {
      return;
    }
    const token = this.storage.getAccessToken();
    if (!token) {
      this.logout();
      return;
    }
    await firstValueFrom(
      this.validateToken().pipe(
        catchError(() => {
          this.logout();
          return of(null);
        }),
      ),
    );
  }

  login(username: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, { username, password }).pipe(
      tap(res => this.handleAuthResponse(res)),
    );
  }

  register(username: string, email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/register`, { username, email, password }).pipe(
      tap(res => this.handleAuthResponse(res)),
    );
  }

  refreshToken(): Observable<AuthResponse> {
    const refreshToken = this.storage.getRefreshToken();
    if (!refreshToken) {
      this.logout();
      throw new Error('No refresh token available');
    }
    return this.http.post<AuthResponse>(`${this.baseUrl}/refresh`, { refreshToken }).pipe(
      tap(res => this.handleAuthResponse(res)),
    );
  }

  validateToken(): Observable<{ userId: string; username: string }> {
    const token = this.storage.getAccessToken();
    return this.http.post<{ userId: string; username: string }>(`${this.baseUrl}/validate`, { token });
  }

  logout(): void {
    this.storage.clearAuth();
  }

  private handleAuthResponse(res: AuthResponse): void {
    this.storage.setAccessToken(res.accessToken);
    this.storage.setRefreshToken(res.refreshToken);
    this.storage.setUserId(res.user.userId);
    this.storage.setAuthState(true);
  }
}
