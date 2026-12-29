import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-game-setup',
  templateUrl: './game-setup.html',
  styleUrl: './game-setup.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class GameSetupComponent {
  expandedItem = signal<string | null>(null);

  toggleItem(id: string): void {
    this.expandedItem.update(current => current === id ? null : id);
  }

  protected readonly setupSteps = [
    { number: 1, title: 'Saluda a tu rival', description: '¡La cortesía es importante!' },
    { number: 2, title: 'Lancen una moneda', description: 'El ganador decide quién empieza.' },
    { number: 3, title: 'Baraja y roba 7 cartas', description: 'Baraja tu mazo de 60 cartas y roba las 7 primeras.' },
    { number: 4, title: 'Pokémon Activo', description: 'Coloca 1 Pokémon Básico boca abajo como tu Pokémon Activo.' },
    { number: 5, title: 'Pokémon en Banca', description: 'Coloca hasta 5 Pokémon Básicos más boca abajo en tu Banca.' },
    { number: 6, title: 'Cartas de Premio', description: 'Separa las 6 primeras cartas de tu mazo boca abajo.' },
    { number: 7, title: 'Revelar Pokémon', description: 'Ambos jugadores dan vuelta sus Pokémon Activos y en Banca.' },
    { number: 8, title: '¡A jugar!', description: 'Empieza el primer turno. ¡Que gane el mejor!' },
  ];
}
