import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ProfileData } from '../models/menu.models';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/users';

  getProfile(): Observable<ProfileData> {
    return this.http.get<ProfileData>(`${this.baseUrl}/me/profile`);
  }

  updateProfile(data: { username: string; email: string; password?: string; imgUrl: string }): Observable<ProfileData> {
    return this.http.put<ProfileData>(`${this.baseUrl}/me/profile`, data);
  }
}
