import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable, shareReplay } from 'rxjs';
import { map } from 'rxjs';
import type { Card } from '../models/card.models';

export interface ApiDeck {
  id: string;
  name: string;
  userId: string;
  staticCardIds: string[];
}

export interface ApiAttack {
  name: string;
  cost: string[];
  damage: string;
  text: string;
}

export interface ApiCard {
  id: string;
  name: string;
  supertype: string;
  rarity: string;
  hp: number | null;
  pokemonType: string;
  stage: string;
  evolvesFrom?: string;
  retreatCost: number | null;
  attacks: ApiAttack[];
  energyType: string;
  effectType: string;
  text: string;
  weaknesses?: { type: string; value: string }[];
  resistances?: { type: string; value: string }[];
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api';

  private decksCache$: Observable<ApiDeck[]> | null = null;

  getDecks(userId?: string): Observable<ApiDeck[]> {
    if (!this.decksCache$) {
      const params = userId ? `?userId=${userId}` : '';
      this.decksCache$ = this.http.get<ApiDeck[]>(`${this.baseUrl}/decks${params}`).pipe(
        shareReplay({ bufferSize: 1, refCount: true }),
      );
    }
    return this.decksCache$;
  }

  getDeck(id: string): Observable<ApiDeck> {
    return this.http.get<ApiDeck>(`${this.baseUrl}/decks/${id}`);
  }

  invalidateDecksCache(): void {
    this.decksCache$ = null;
  }

  // ─── Cache de cartas crudas (ApiCard) ────────────────────────────────────
  private cardsCache$: Observable<ApiCard[]> | null = null;

  getAllCards(): Observable<ApiCard[]> {
    if (!this.cardsCache$) {
        this.cardsCache$ = this.http.get<any>(`${this.baseUrl}/cards/paginated?page=0&size=1000`).pipe(
        map(response => response.content as any[]),
        map(cards => cards.map(card => this.fromBackendCard(card))),
        shareReplay({ bufferSize: 1, refCount: true }),
      );
    }
    return this.cardsCache$;
  }

  // ─── Cache de cartas mapeadas (Card[]) ──────────────────────────────────
  private mappedCardsCache$: Observable<Card[]> | null = null;

  /** Devuelve las cartas ya mapeadas al modelo `Card` (caché automático) */
  getAllCardsMapped(): Observable<Card[]> {
    if (!this.mappedCardsCache$) {
      this.mappedCardsCache$ = this.getAllCards().pipe(
        map(apiCards => apiCards.map(ApiService.apiCardToCard)),
        shareReplay({ bufferSize: 1, refCount: true }),
      );
    }
    return this.mappedCardsCache$;
  }

  invalidateCardsCache(): void {
    this.cardsCache$ = null;
    this.mappedCardsCache$ = null;
  }

  // ─── Otros endpoints ──────────────────────────────────────────────────────

  getLobbyRooms(): Observable<import('../models/menu.models').LobbyRoom[]> {
    return this.http.get<import('../models/menu.models').LobbyRoom[]>(`${this.baseUrl}/games/lobby`);
  }

  createGame(userId: string, deckId?: string): Observable<{ gameId: string }> {
    return this.http.post<{ gameId: string }>(`${this.baseUrl}/games`, { userId, deckId });
  }

  getGame(gameId: string): Observable<{ gameId: string; phase: string }> {
    return this.http.get<{ gameId: string; phase: string }>(`${this.baseUrl}/games/${gameId}`);
  }

  cancelGame(gameId: string, userId: string): Observable<any> {
    return this.http.delete(`${this.baseUrl}/games/${gameId}`, { params: { userId } });
  }

  joinGame(gameId: string, userId: string, deckId?: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/games/${gameId}/join`, { userId, deckId });
  }

  setDeck(gameId: string, userId: string, deckId: string, context?: HttpContext): Observable<any> {
    return this.http.post(`${this.baseUrl}/games/${gameId}/set-deck`, { userId, deckId }, { context });
  }

  leaveGame(gameId: string, userId: string): Observable<any> {
    return this.http.post(`${this.baseUrl}/games/${gameId}/leave`, { userId });
  }

  createDeck(dto: Partial<ApiDeck>): Observable<ApiDeck> {
    return this.http.post<ApiDeck>(`${this.baseUrl}/decks`, dto);
  }

  updateDeck(id: string, dto: Partial<ApiDeck>): Observable<ApiDeck> {
    return this.http.put<ApiDeck>(`${this.baseUrl}/decks/${id}`, dto);
  }

  deleteDeck(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/decks/${id}`);
  }

  // ─── Transformadores estáticos ──────────────────────────────────────────

  /** Convert ApiCard to frontend Card model */
  static apiCardToCard(api: ApiCard): Card {
    const lastDash = api.id.lastIndexOf('-');
    const setId = api.id.substring(0, lastDash);
    const number = api.id.substring(lastDash + 1);

    return {
      id: api.id,
      name: api.name,
      nameLower: api.name.toLowerCase(),
      supertype: api.supertype as 'POKEMON' | 'TRAINER' | 'ENERGY',
      rarity: api.rarity,
      hp: api.hp ?? undefined,
      pokemonType: api.pokemonType,
      stage: api.stage,
      evolvesFrom: api.evolvesFrom,
      retreatCost: api.retreatCost ?? undefined,
      energyType: api.energyType,
      effectType: api.effectType,
      text: api.text,
      attacks: api.attacks?.map(a => ({ name: a.name, cost: a.cost, damage: a.damage, text: a.text })),
      weaknesses: api.weaknesses,
      resistances: api.resistances,
      imageSmall: `https://images.pokemontcg.io/${setId}/${number}.png`,
      imageLarge: `https://images.pokemontcg.io/${setId}/${number}_hires.png`,
    };
  }

  private fromBackendCard(raw: any): ApiCard {
    const supertype = raw.supertype
      || (raw.hp != null ? 'POKEMON' : '')
      || (raw.energyType ? 'ENERGY' : '')
      || (raw.effectType ? 'TRAINER' : '')
      || '';

    return {
      id: raw.id ?? '',
      name: raw.name ?? '',
      supertype,
      rarity: raw.rarity ?? '',
      hp: raw.hp ?? null,
      pokemonType: raw.pokemonType || (raw.types?.length ? raw.types[0] : ''),
      stage: raw.stage ?? '',
      evolvesFrom: raw.evolvesFrom ?? undefined,
      retreatCost: raw.retreatCost ?? raw.convertedRetreatCost ?? null,
      attacks: (raw.attacks || []).map((att: any) => ({
        name: att.name ?? '',
        cost: this.energyCostToArray(att.energyCost),
        damage: att.baseDamage != null ? String(att.baseDamage) : (att.damage ?? ''),
        text: att.text ?? '',
      })),
      energyType: raw.energyType ?? '',
      effectType: raw.effectType ?? '',
      text: raw.text ?? '',
      weaknesses: (raw.weaknesses || []).map((w: any) => ({
        type: typeof w === 'string' ? w.split(':')[0] : w.type,
        value: typeof w === 'string' ? w.split(':')[1] || 'x2' : w.value,
      })),
      resistances: (raw.resistances || []).map((r: any) => ({
        type: typeof r === 'string' ? r.split(':')[0] : r.type,
        value: typeof r === 'string' ? r.split(':')[1] || '-20' : r.value,
      })),
    };
  }

  private energyCostToArray(energyCost: Record<string, number> | undefined | null): string[] {
    if (!energyCost) return [];
    const cost: string[] = [];
    for (const [type, count] of Object.entries(energyCost)) {
      for (let i = 0; i < count; i++) {
        cost.push(type);
      }
    }
    return cost;
  }
}
