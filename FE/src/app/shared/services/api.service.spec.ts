import { TestBed } from '@angular/core/testing';
import { HttpClient } from '@angular/common/http';
import { of } from 'rxjs';
import { ApiService, ApiCard } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let httpMock: any;

  const mockApiCard: ApiCard = {
    id: 'base1-1',
    name: 'Bulbasaur',
    supertype: 'POKEMON',
    rarity: 'Common',
    hp: 60,
    pokemonType: 'Grass',
    stage: 'BASIC',
    retreatCost: 1,
    attacks: [{ name: 'Tackle', cost: ['COLORLESS'], damage: '10', text: '' }],
    energyType: '',
    effectType: '',
    text: '',
  };

  beforeEach(() => {
    httpMock = {
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
      delete: vi.fn()
    } as any;
    TestBed.configureTestingModule({
      providers: [
        ApiService,
        { provide: HttpClient, useValue: httpMock },
      ],
    });

    service = TestBed.inject(ApiService);
  });

  afterEach(() => {
    service.invalidateDecksCache();
    service['cardsCache$'] = null as any;
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('getDecks should cache result', () => {
    const decks = [{ id: 'deck-1', name: 'Test Deck', userId: 'user1', staticCardIds: [] }];
    httpMock.get.mockReturnValue(of(decks));

    service.getDecks('user1').subscribe(result => {
      expect(result).toEqual(decks);
    });

    service.getDecks('user1').subscribe(result => {
      expect(result).toEqual(decks);
    });

    expect(httpMock.get).toHaveBeenCalledTimes(1);
  });

  it('invalidateDecksCache should reset cache', () => {
    const decks = [{ id: 'deck-1', name: 'Test Deck', userId: 'user1', staticCardIds: [] }];
    httpMock.get.mockReturnValue(of(decks));

    service.getDecks('user1').subscribe();
    service.invalidateDecksCache();
    service.getDecks('user1').subscribe();

    expect(httpMock.get).toHaveBeenCalledTimes(2);
  });

  it('getDeck should call correct endpoint', () => {
    const deck = { id: 'deck-1', name: 'Test', userId: 'user1', staticCardIds: [] };
    httpMock.get.mockImplementation((url: string) =>
      url === '/api/decks/deck-1' ? of(deck) : of(null)
    );

    service.getDeck('deck-1').subscribe(result => {
      expect(result).toEqual(deck);
    });

    expect(httpMock.get).toHaveBeenCalledWith('/api/decks/deck-1');
  });

  it('getAllCards should cache result', () => {
    const apiResponse = { content: [mockApiCard] };
    httpMock.get.mockReturnValue(of(apiResponse));

    service.getAllCards().subscribe(cards => {
      expect(cards.length).toBe(1);
      expect(cards[0].id).toBe('base1-1');
    });

    service.getAllCards().subscribe(cards => {
      expect(cards.length).toBe(1);
    });

    expect(httpMock.get).toHaveBeenCalledTimes(1);
  });

  it('apiCardToCard should convert correctly', () => {
    const card = ApiService.apiCardToCard(mockApiCard);
    expect(card.id).toBe('base1-1');
    expect(card.name).toBe('Bulbasaur');
    expect(card.supertype).toBe('POKEMON');
    expect(card.hp).toBe(60);
    expect(card.attacks?.length).toBe(1);
    expect(card.imageSmall).toContain('pokemontcg.io');
  });

  it('apiCardToCard should handle missing fields', () => {
    const minimalCard: ApiCard = {
      id: 'base1-1',
      name: 'Bulbasaur',
      supertype: 'POKEMON',
      rarity: '',
      hp: null,
      pokemonType: '',
      stage: '',
      retreatCost: null,
      attacks: [],
      energyType: '',
      effectType: '',
      text: '',
    };
    const card = ApiService.apiCardToCard(minimalCard);
    expect(card.id).toBe('base1-1');
    expect(card.hp).toBeUndefined();
    expect(card.retreatCost).toBeUndefined();
  });

  it('createGame should call correct endpoint', () => {
    httpMock.post.mockImplementation((url: string, body: any) =>
      url === '/api/games' && body.userId === 'user1' ? of({ gameId: 'game-1' }) : of(null)
    );

    service.createGame('user1').subscribe(result => {
      expect(result.gameId).toBe('game-1');
    });

    expect(httpMock.post).toHaveBeenCalledWith('/api/games', { userId: 'user1' });
  });

  it('joinGame should call correct endpoint', () => {
    httpMock.post.mockImplementation((url: string) =>
      url === '/api/games/game-1/join' ? of({}) : of(null)
    );

    service.joinGame('game-1', 'user1').subscribe();
    expect(httpMock.post).toHaveBeenCalledWith('/api/games/game-1/join', { userId: 'user1' });
  });

  it('getLobbyRooms should call correct endpoint', () => {
    httpMock.get.mockImplementation((url: string) =>
      url === '/api/games/lobby' ? of([]) : of(null)
    );
    service.getLobbyRooms().subscribe();
    expect(httpMock.get).toHaveBeenCalledWith('/api/games/lobby');
  });
});
