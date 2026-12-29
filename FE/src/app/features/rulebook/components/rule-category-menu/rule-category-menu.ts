import { Component, input, output, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-rule-category-menu',
  templateUrl: './rule-category-menu.html',
  styleUrl: './rule-category-menu.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class RuleCategoryMenuComponent {
  activeCategory = input.required<string>();
  categorySelected = output<string>();

  protected readonly categories = [
    { id: 'basic-rules', label: 'Reglas Básicas' },
    { id: 'game-setup', label: 'Preparación del Juego' },
    { id: 'card-types', label: 'Tipos de Cartas' },
    { id: 'turn-phases', label: 'Fases del Turno' },
    { id: 'battle-damage', label: 'Batalla y Daño' },
    { id: 'special-conditions', label: 'Condiciones Especiales' },
    { id: 'faq', label: 'Preguntas Frecuentes' },
  ];

  selectCategory(category: string): void {
    this.categorySelected.emit(category);
  }
}
