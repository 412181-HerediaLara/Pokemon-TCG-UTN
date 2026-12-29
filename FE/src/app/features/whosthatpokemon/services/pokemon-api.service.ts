import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';

export interface PokemonListItem {
  name: string;
  url: string;
}

@Injectable({ providedIn: 'root' })
export class PokemonApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'https://pokeapi.co/api/v2/pokemon/';

  getPokemonList(limit: number = 802): Observable<PokemonListItem[]> {
    return this.http
      .get<{ results: PokemonListItem[] }>(`${this.baseUrl}?limit=${limit}`)
      .pipe(map(res => res.results));
  }
}
