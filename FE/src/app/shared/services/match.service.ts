import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { MatchEntry, MatchResultData } from '../models/menu.models';

export interface MatchHistoryResponse {
  matches: MatchEntry[];
}

@Injectable({ providedIn: 'root' })
export class MatchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/match-results';

  getByPlayerId(playerId: string): Observable<MatchEntry[]> {
    return this.http.get<MatchEntry[]>(`${this.baseUrl}/by-player/${playerId}`);
  }
}
