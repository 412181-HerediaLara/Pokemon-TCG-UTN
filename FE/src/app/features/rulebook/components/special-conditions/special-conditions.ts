import { Component, signal, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-special-conditions',
  templateUrl: './special-conditions.html',
  styleUrl: './special-conditions.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SpecialConditionsComponent {
  expandedItem = signal<string | null>(null);

  toggleItem(id: string): void {
    this.expandedItem.update(current => current === id ? null : id);
  }

  protected readonly conditions = [
    {
      name: 'Envenenado',
      symbol: 'Ve',
      badge: 'bg-purple-900 text-purple-200 border-purple-700',
      effect: '<p>Entre turno y turno, coloca <strong class="text-red-400">1 contador de daño</strong> sobre el Pokémon Envenenado.</p><p class="text-blue-400 text-xs mt-1">Usa el marcador de Envenenado para recordarlo.</p>'
    },
    {
      name: 'Quemado',
      symbol: 'Qm',
      badge: 'bg-red-900 text-red-200 border-red-700',
      effect: '<p>Entre turno y turno, lanza 1 moneda. Si sale <strong class="text-red-400">cruz</strong>, coloca <strong class="text-yellow-300">2 contadores de daño</strong> sobre el Pokémon.</p><p class="text-blue-400 text-xs mt-1">Usa el marcador de Quemado. Si recibe otro Quemado, se reemplaza.</p>'
    },
    {
      name: 'Dormido',
      symbol: 'Dm',
      badge: 'bg-indigo-900 text-indigo-200 border-indigo-700',
      effect: '<p>No puede <strong class="text-red-400">atacar</strong> ni <strong class="text-red-400">retirarse</strong>.</p><p>Entre turno y turno, lanza 1 moneda. Si sale <strong class="text-green-400">cara</strong>, se despierta. Gira la carta 90° anti-horario.</p>'
    },
    {
      name: 'Paralizado',
      symbol: 'Pz',
      badge: 'bg-yellow-900 text-yellow-200 border-yellow-700',
      effect: '<p>No puede <strong class="text-red-400">atacar</strong> ni <strong class="text-red-400">retirarse</strong>.</p><p>Al final del turno del afectado, se recupera automáticamente. Gira la carta 90° horario.</p>'
    },
    {
      name: 'Confundido',
      symbol: 'Cf',
      badge: 'bg-pink-900 text-pink-200 border-pink-700',
      effect: '<p>Antes de atacar, lanza 1 moneda:</p><ul class="list-disc list-inside"><li><strong class="text-green-400">Cara:</strong> El ataque funciona normalmente</li><li><strong class="text-red-400">Cruz:</strong> Recibe <strong class="text-yellow-300">3 contadores de daño</strong> y el ataque termina</li></ul>'
    },
  ];
}
