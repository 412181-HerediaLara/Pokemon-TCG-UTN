export interface Card {
  id: string;
  name: string;
  nameLower: string;
  supertype: 'POKEMON' | 'TRAINER' | 'ENERGY';
  rarity: string;
  hp?: number;
  pokemonType?: string;
  stage?: string;
  evolvesFrom?: string;
  retreatCost?: number;
  energyType?: string;
  effectType?: string;
  text?: string;
  attacks?: CardAttack[];
  weaknesses?: WeakResistance[];
  resistances?: WeakResistance[];
  imageSmall?: string;
  imageLarge?: string;
}

export interface CardAttack {
  name: string;
  cost: string[];
  damage: string;
  text: string;
}

export interface WeakResistance {
  type: string;
  value: string;
}
