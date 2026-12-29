export interface MenuItem {
  id: string;
  label: string;
  icon: string;
  route: string | null;
  enabled: boolean;
}

export type ScreenType =
  | 'welcome'
  | 'profile'
  | 'lobbies'
  | 'match-history'
  | 'deck-selection'
  | 'deck-builder'
  | 'card-viewer'
  | 'rules'
  | 'login'
  | 'register'
  | 'match-result'
  | 'game-waiting'
  | 'whosthatpokemon'
  | 'friends'
  | 'logout'
  | null;

export interface ScreenContent {
  type: ScreenType;
  data: unknown;
}

export interface MenuState {
  currentSection: ScreenType;
  selectedIndex: number;
  showLanguageModal: boolean;
  focusPanel: 'menu' | 'content';
}

// ── Deck ───────────────────────────────────────────────────────
export interface Deck {
  id: string;
  name: string;
  cardCount: number;
  isActive: boolean;
  energyDistribution: EnergyDistribution[];
}

export interface EnergyDistribution {
  type: string;
  percentage: number;
}

// ── Rules / Rulebook ───────────────────────────────────────────
export interface RuleSection {
  title: string;
  content: string;
  icon: string;
}

export interface RulesContent {
  sections: RuleSection[];
}

// ── User Profile ───────────────────────────────────────────────
export interface ProfileData {
  username: string;
  avatarUrl: string;
  rank: string;
  rankIcon: string;
  totalGames: number;
  wins: number;
  losses: number;
  winRate: number;
}

// ── Settings / Configuration ───────────────────────────────────
export interface SettingsData {
  masterVolume: number;
  musicVolume: number;
  sfxVolume: number;
  screenResolution: string;
  graphicsQuality: string;
  email: string;
}

// ── Lobby / Matchmaking ────────────────────────────────────────
export interface LobbyRoom {
  gameId: string;
  hostId: string;
  matchCode: string;             // Agregado para F2
  player2Id: string | null;       // Agregado para F2
  phase: string;                 // Agregado para F2
  player1Username: string;       // Agregado para F2
  player2Username: string | null; // Agregado para F2
}

// ── Match History ──────────────────────────────────────────────
export interface MatchEntry {
  id: string;
  result: 'win' | 'loss';
  opponent: string;
  duration: string;
  date: string;
  rounds: number;
}

export interface MatchHistoryData {
  matches: MatchEntry[];
}

// ── Match Result ───────────────────────────────────────────────
export interface MatchResultData {
  isVictory: boolean;
  condition: string;
  duration: string;
  totalDamageDealt: number;
  roundsPlayed: number;
}

// ── Language ───────────────────────────────────────────────────
export interface Language {
  code: string;
  name: string;
  flag: string;
}

export type MenuSectionId =
  | 'profile'
  | 'lobbies'
  | 'match-history'
  | 'deck-selection'
  | 'card-viewer'
  | 'rules'
  | 'whosthatpokemon'
  | 'friends'
  | 'logout'
  | 'login'
  | 'register';
