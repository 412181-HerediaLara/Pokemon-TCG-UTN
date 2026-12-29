import { Component, ChangeDetectionStrategy } from '@angular/core';

@Component({
  selector: 'app-card-types',
  templateUrl: './card-types.html',
  styleUrl: './card-types.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardTypesComponent {
  protected readonly energyTypes = [
    { name: 'Planta', symbol: 'Gr', color: 'bg-green-700 text-green-200', description: 'Curación' },
    { name: 'Fuego', symbol: 'Fg', color: 'bg-red-700 text-red-200', description: 'Alto daño' },
    { name: 'Agua', symbol: 'Ag', color: 'bg-blue-700 text-blue-200', description: 'Movilidad' },
    { name: 'Rayo', symbol: 'Ry', color: 'bg-yellow-600 text-yellow-200', description: 'Parálisis' },
    { name: 'Psíquica', symbol: 'Ps', color: 'bg-purple-700 text-purple-200', description: 'Condiciones' },
    { name: 'Lucha', symbol: 'Lc', color: 'bg-amber-700 text-amber-200', description: 'Riesgo' },
    { name: 'Oscura', symbol: 'Os', color: 'bg-gray-700 text-gray-200', description: 'Descartes' },
    { name: 'Metálica', symbol: 'Mt', color: 'bg-zinc-600 text-zinc-200', description: 'Resistencia' },
    { name: 'Hada', symbol: 'Hd', color: 'bg-pink-700 text-pink-200', description: 'Protección' },
    { name: 'Dragón', symbol: 'Dr', color: 'bg-indigo-700 text-indigo-200', description: '2 tipos' },
    { name: 'Incolora', symbol: 'In', color: 'bg-slate-600 text-slate-200', description: 'Cualquiera' },
  ];
}
