import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-turn-phases',
  templateUrl: './turn-phases.html',
  styleUrl: './turn-phases.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class TurnPhasesComponent {
  expandedItem = signal<string | null>(null);

  toggleItem(id: string): void {
    this.expandedItem.update(current => current === id ? null : id);
  }

  protected readonly phases = [
    {
      id: 'draw',
      number: 1,
      title: '1. Roba 1 carta',
      content: '<p class="leading-relaxed">Empieza tu turno robando 1 carta de tu mazo. Si no quedan cartas en tu mazo y no puedes robar, <strong class="text-red-400">pierdes la partida</strong>.</p>'
    },
    {
      id: 'actions',
      number: 2,
      title: '2. Fase de Acción',
      content: `<p class="leading-relaxed mb-2">Puedes realizar estas acciones en cualquier orden:</p>
<ul class="list-disc list-inside space-y-1">
  <li><strong class="text-blue-300">A. Colocar Pokémon Básico:</strong> Todos los que quieras en tu Banca (máx. 5)</li>
  <li><strong class="text-blue-300">B. Evolucionar:</strong> Todos los que quieras. No puedes evolucionar en el primer turno ni en el mismo turno que pusiste al Pokémon</li>
  <li><strong class="text-blue-300">C. Unir Energía:</strong> Solo 1 carta de Energía por turno desde tu mano</li>
  <li><strong class="text-blue-300">D. Jugar Entrenadores:</strong> Objetos (todas), Partidarios (1), Estadios (1)</li>
  <li><strong class="text-blue-300">E. Retirar Pokémon:</strong> Una vez por turno. Descarta Energías según coste de retirada</li>
  <li><strong class="text-blue-300">F. Usar Habilidades:</strong> Todas las que quieras. No son ataques</li>
</ul>`
    },
    {
      id: 'attack',
      number: 3,
      title: '3. Ataca y termina el turno',
      content: `<p class="leading-relaxed">Para atacar:</p>
<ol class="list-decimal list-inside space-y-1 mt-2">
  <li>Verifica que tu Pokémon Activo tenga la Energía necesaria</li>
  <li>Comprueba la Debilidad (×2) y Resistencia (−30/−20) del rival</li>
  <li>Coloca contadores de daño (1 cada 10 de daño)</li>
  <li>Si el rival queda Fuera de Combate, toma 1 carta de Premio</li>
</ol>`
    },
  ];
}
