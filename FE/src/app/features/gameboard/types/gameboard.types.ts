// Game Types — mirrors BE DTOs. Single source of truth for FE.

export enum GamePhase {
  AWAITING_PLAYERS = 'AWAITING_PLAYERS',
  SETUP = 'SETUP',
  ACTIVE_PLAY = 'ACTIVE_PLAY',
  FINISHED = 'FINISHED',
  CANCELLED = 'CANCELLED',
}

export enum TurnPhase {
  DRAW_CARD = 'DRAW_CARD',
  MAIN_ACTION = 'MAIN_ACTION',
  ATTACK_EXECUTION = 'ATTACK_EXECUTION',
  BETWEEN_TURNS = 'BETWEEN_TURNS',
}

export enum CardState {
  ASLEEP = 'ASLEEP',
  BURNED = 'BURNED',
  CONFUSED = 'CONFUSED',
  PARALYZED = 'PARALYZED',
  POISONED = 'POISONED',
}

export type PlayAction = 'PLAY_BASIC' | 'ATTACH_ENERGY' | 'EVOLVE' | 'TRAINER' | 'ATTACH_TOOL';
export type ActionType = 'EVOLVE' | 'ATTACH_ENERGY' | 'PLAY_TRAINER' | 'RETREAT' | 'ATTACK' | 'END_TURN' | 'USE_ABILITY';

export enum GameEventType {
  GAME_STATE_UPDATE = 'GAME_STATE_UPDATE',
  COMBAT_LOG = 'COMBAT_LOG',
  GAME_OVER = 'GAME_OVER',
  TURN_START = 'TURN_START',
  CHAT = 'CHAT',
  ERROR = 'ERROR',
  INFO = 'INFO',
}

export enum VictoryType {
  PRIZE_OUT = 'PRIZE_OUT',
  BENCH_OUT = 'BENCH_OUT',
  DECK_OUT = 'DECK_OUT',
  TIMEOUT = 'TIMEOUT',
  CONCEDE = 'CONCEDE',
}

export interface GameStateDTO {
  gameId: string;
  phase: GamePhase;
  turnPhase: TurnPhase;
  turnPlayerId: string;
  turnExpiresAt: string;
  players: Record<string, PlayerStateDTO>;
  stadium: ActiveCardDTO | null;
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
}

export interface ActiveCardDTO {
  instanceId: string;
  staticCardId: string;
  damageCounters: number;
  attachedEnergyCount: number;
  statusConditions: CardState[];
  attachedToolId?: string;
  maxHp?: number;
  currentHp?: number;
}

export interface GameOverPayload {
  result: string;
  reason: string;
  gameId: string;
}

export interface GameEventMessage {
  type: GameEventType;
  payload: GameStateDTO | MatchResultDTO | ChatMessage | GameOverPayload | string;
  timestamp: string;
}

export interface ChatMessage {
  gameId: string;
  senderId: string;
  senderName?: string;
  message: string;
  timestamp: string;
}

export interface DrawCardPayload {
  gameId: string;
  userId: string;
}

export interface PlayCardPayload {
  gameId: string;
  userId: string;
  cardId: string;
  actionType: PlayAction;
  targetInstanceId?: string;
}

export interface AttackPayload {
  gameId: string;
  userId: string;
  attackIndex: number;
}

export interface RetreatPayload {
  gameId: string;
  userId: string;
  benchTargetInstanceId: string;
}

export interface MatchResultDTO {
  id: number;
  gameId: string;
  winnerId: string;
  loserId: string;
  victoryType: VictoryType;
  winnerEloBefore: number;
  loserEloBefore: number;
  eloChange: number;
  playedAt: string;
  durationSeconds: number;
}

export interface CombatLogEntry {
  id: number;
  gameId: string;
  playerId: string;
  opponentId: string;
  actionType: string;
  phase: TurnPhase;
  description: string;
  timestamp: string;
  turnNumber: number;
}
