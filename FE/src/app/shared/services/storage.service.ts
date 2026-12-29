import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class StorageService {
  private readonly prefix = 'pokedex_';
  audioMuted = signal<boolean>(localStorage.getItem('audioMuted') === 'true');
  //audioMuted = signal(this.load<boolean>('audioMuted', false));
  currentLanguage = signal(this.load<string>('language', 'en'));
  zoomLevel = signal(this.load<number>('zoom', 120));
  soundVolume = signal(this.load<number>('volume', 80));
  userId = signal(this.load<string>('userId', ''));
  username = signal(this.load<string>('username', ''));
  isAuthenticated = signal(this.load<boolean>('isAuthenticated', false));
  activeGameId = signal(this.load<string | null>('activeGameId', null));

  save<T>(key: string, value: T): void {
    try {
      localStorage.setItem(this.prefix + key, JSON.stringify(value));
    } catch {
      console.warn('localStorage is full or unavailable');
    }
  }

  load<T>(key: string, fallback: T): T {
    try {
      const raw = localStorage.getItem(this.prefix + key);
      return raw !== null ? (JSON.parse(raw) as T) : fallback;
    } catch {
      return fallback;
    }
  }

  remove(key: string): void {
    localStorage.removeItem(this.prefix + key);
  }

  setAudioMuted(value: boolean): void {
    this.audioMuted.set(value);
    this.save('audioMuted', value);
  }

  setLanguage(lang: string): void {
    this.currentLanguage.set(lang);
    this.save('language', lang);
  }

  setZoom(level: number): void {
    this.zoomLevel.set(level);
    this.save('zoom', level);
  }

  setVolume(level: number): void {
    this.soundVolume.set(level);
    this.save('volume', level);
  }

  setUserId(id: string): void {
    this.userId.set(id);
    this.save('userId', id);
  }

  setUsername(name: string): void {
    this.username.set(name);
    this.save('username', name);
  }

  setAuthState(authenticated: boolean): void {
    this.isAuthenticated.set(authenticated);
    this.save('isAuthenticated', authenticated);
  }

  setAccessToken(token: string): void {
    this.save('accessToken', token);
  }

  getAccessToken(): string | null {
    return this.load<string | null>('accessToken', null);
  }

  setRefreshToken(token: string): void {
    this.save('refreshToken', token);
  }

  getRefreshToken(): string | null {
    return this.load<string | null>('refreshToken', null);
  }

  setActiveGameId(gameId: string): void {
    this.activeGameId.set(gameId);
    this.save('activeGameId', gameId);
  }

  clearActiveGameId(): void {
    this.activeGameId.set(null);
    this.remove('activeGameId');
  }

  clearAuth(): void {
    this.userId.set('');
    this.isAuthenticated.set(false);
    this.remove('userId');
    this.remove('isAuthenticated');
    this.remove('accessToken');
    this.remove('refreshToken');
    this.clearActiveGameId();
  }
}
