export function energyColor(type: string): string {
  const map: Record<string, string> = {
    Fire: '#FF5252', FIRE: '#FF5252',
    Water: '#4FC3F7', WATER: '#4FC3F7',
    Grass: '#8BC34A', GRASS: '#8BC34A',
    Lightning: '#FFEB3B', LIGHTNING: '#FFEB3B',
    Psychic: '#E91E63', PSYCHIC: '#E91E63',
    Fighting: '#F44336', FIGHTING: '#F44336',
    Darkness: '#607D8B', DARKNESS: '#607D8B',
    Metal: '#9E9E9E', METAL: '#9E9E9E',
    Fairy: '#F48FB1', FAIRY: '#F48FB1',
    Dragon: '#795548', DRAGON: '#795548',
    Colorless: '#888', COLORLESS: '#888',
  };
  return map[type] ?? '#888';
}
