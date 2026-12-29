import { Injectable } from '@angular/core';
import { ApiDeck } from './api.service';

@Injectable({ providedIn: 'root' })
export class DeckCodeService {
  /**
   * Exporta un mazo a un código compartible (base64).
   * @param deck - El mazo (ApiDeck) o un array de IDs de cartas.
   * @returns Código en base64.
   */
  exportDeck(deck: ApiDeck | string[]): string {
    const ids = Array.isArray(deck) ? deck : deck.staticCardIds;
    const json = JSON.stringify(ids);
    return btoa(encodeURIComponent(json));
  }

  /**
   * Importa un código y devuelve la lista de IDs de cartas.
   * @param code - Código en base64.
   * @returns Array de IDs de cartas.
   * @throws Si el código no es válido.
   */
  importDeck(code: string): string[] {
    try {
      const json = decodeURIComponent(atob(code.trim()));
      const ids = JSON.parse(json);
      if (!Array.isArray(ids)) throw new Error('Invalid deck code');
      return ids;
    } catch (e) {
      throw new Error('Invalid deck code');
    }
  }
}
