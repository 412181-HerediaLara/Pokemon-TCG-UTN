export enum GamePhase {
  AWAITING_PLAYERS = 'AWAITING_PLAYERS',
  SETUP            = 'SETUP',
  ACTIVE_PLAY      = 'ACTIVE_PLAY',
  FINISHED         = 'FINISHED',
  CANCELLED        = 'CANCELLED',
  SUDDEN_DEATH     = 'SUDDEN_DEATH',
}

export enum TurnPhase {
  DRAW_CARD = 'DRAW_CARD',
  MAIN_ACTION = 'MAIN_ACTION',
  ATTACK_EXECUTION = 'ATTACK_EXECUTION',
  BETWEEN_TURNS = 'BETWEEN_TURNS',
}

export enum CardState {
  ASLEEP = 'ASLEEP',
  CONFUSED = 'CONFUSED',
  PARALYZED = 'PARALYZED',
  BURNED = 'BURNED',
  POISONED = 'POISONED',
}

export interface ActiveCardDTO {
  instanceId: string;
  staticCardId: string;
  damageCounters: number;
  attachedEnergyCount: number;
  statusConditions: CardState[];
  attachedToolId?: string;
}

export interface PlayerStateDTO {
  playerId: string;
  userId: string;
  activePokemon: ActiveCardDTO | null;
  hand: ActiveCardDTO[];
  bench: ActiveCardDTO[];
  deckCardIds: string[];
  prizeCardIds: string[];
  discardPile: string[];
  mulligansReceived?: number;
}

export interface GameStateDTO {
  gameId: string;
  phase: GamePhase;
  turnPhase: TurnPhase;
  turnPlayerId: string;
  turnExpiresAt?: string;
  players: Record<string, PlayerStateDTO>;
  stadium?: ActiveCardDTO | null;
}

export interface GameOverDTO {
  result?: { winnerId?: string; reason?: string };
  reason?: string;
  gameId?: string;
}
