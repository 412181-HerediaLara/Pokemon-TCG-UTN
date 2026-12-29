import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/pokedex/pages/pokedex-page/pokedex-page').then(m => m.PokedexPage)
  },
  {
    path: 'pokedex',
    redirectTo: ''
  },
  {
    path: 'gameboard',
    loadComponent: () => import('./features/gameboard/gameboard').then(m => m.Gameboard),
    canActivate: [authGuard]
  },
  {
    path: 'deck-builder',
    loadComponent: () => import('./features/deck-builder/deck-builder').then(m => m.DeckBuilder),
    canActivate: [authGuard]
  },
  {
    path: 'rules',
    loadComponent: () => import('./features/rulebook/rulebook').then(m => m.Rulebook),
    canActivate: [authGuard]
  },
  {
    path: 'card-viewer',
    loadComponent: () => import('./features/card-viewer/card-viewer').then(m => m.CardViewer)
  },
  {
    path: 'whosthatpokemon',
    loadComponent: () => import('./features/whosthatpokemon/whosthatpokemon').then(m => m.WhosThatPokemon)
  },
  {
    path: 'lobby',
    loadComponent: () => import('./features/lobby/lobby').then(m => m.Lobby),
    canActivate: [authGuard]
  },
  {
    path: '**',
    redirectTo: ''
  }
];
