import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-faq',
  templateUrl: './faq.html',
  styleUrl: './faq.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class FaqComponent {
  expandedItem = signal<number | null>(null);

  toggleItem(id: number): void {
    this.expandedItem.update(current => current === id ? null : id);
  }

  protected readonly faqs = [
    {
      id: 1,
      question: '¿Puedo evolucionar un Pokémon en mi primer turno?',
      answer: 'No. <strong class="text-red-400">Ningún jugador puede evolucionar en su primer turno</strong>. Tampoco puedes evolucionar un Pokémon en el mismo turno en que lo colocaste en juego. Debe esperar al menos un turno completo.'
    },
    {
      id: 2,
      question: '¿Cuántas cartas de Energía puedo colocar por turno?',
      answer: 'Solo puedes unir <strong class="text-yellow-300">1 carta de Energía Básica por turno</strong> desde tu mano. Sin embargo, algunas cartas de Entrenador o habilidades de Pokémon pueden permitir colocar Energías adicionales.'
    },
    {
      id: 3,
      question: '¿Qué pasa si mi Pokémon Activo es noqueado y no tengo Banca?',
      answer: 'Si tu Pokémon Activo es noqueado y no tienes Pokémon en Banca para reemplazarlo, <strong class="text-red-400">pierdes la partida inmediatamente</strong>. Siempre intenta mantener al menos un Pokémon en la Banca.'
    },
    {
      id: 4,
      question: '¿Qué es un Mulligan?',
      answer: 'Ocurre cuando <strong class="text-blue-300">no tienes ningún Pokémon Básico</strong> en tu mano inicial. Debes enseñar tu mano al rival, barajar todo y robar 7 cartas nuevas. Por cada mulligan que haga tu rival, tú robas 1 carta extra.'
    },
    {
      id: 5,
      question: '¿Qué es una partida de Muerte Súbita?',
      answer: 'Si ambos jugadores ganan al mismo tiempo, se juega una partida de Muerte Súbita: <strong class="text-yellow-300">1 sola carta de Premio</strong> en lugar de 6. Se lanza moneda para decidir quién empieza y se juega una partida normal. Se repite hasta que alguien gane.'
    },
    {
      id: 7,
      question: '¿Puedo atacar después de retirar a mi Pokémon?',
      answer: '¡Sí! Si retiras a tu Pokémon Activo y traes uno nuevo de la Banca, <strong class="text-green-400">puedes atacar con el nuevo Pokémon</strong> en el mismo turno (si tiene Energía suficiente).'
    },
    {
      id: 8,
      question: '¿Qué cartas de Entrenador puedo jugar por turno?',
      answer: '<ul class="list-disc list-inside space-y-1"><li><strong class="text-blue-300">Objetos:</strong> Todas las que quieras</li><li><strong class="text-blue-300">Partidarios:</strong> Solo <strong class="text-red-400">1</strong> por turno</li><li><strong class="text-blue-300">Estadios:</strong> Solo <strong class="text-red-400">1</strong> por turno (reemplaza al Estadio activo)</li></ul>'
    },
    {
      id: 9,
      question: '¿Los Pokémon en Banca reciben daño?',
      answer: 'Algunos ataques pueden hacer daño a Pokémon en Banca, pero <strong class="text-yellow-300">no aplican Debilidad ni Resistencia</strong> al daño recibido en Banca.'
    },
  ];
}
