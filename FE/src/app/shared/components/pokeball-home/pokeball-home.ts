import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-pokeball-home',
  imports: [RouterLink],
  template: `
    <a routerLink="/" class="pokeball-home" aria-label="Go to Pokédex / Home">
      <img src="/pokeball.svg" alt="Home" width="24" height="24" />
    </a>
  `,
  styles: [`
    :host {
      position: fixed;
      top: 12px;
      left: 12px;
      z-index: 10000;
    }
    .pokeball-home {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 40px;
      height: 40px;
      background: rgba(10, 10, 26, 0.85);
      border-radius: 50%;
      border: 1px solid rgba(255, 255, 255, 0.1);
      cursor: pointer;
      transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
      backdrop-filter: blur(4px);
    }
    .pokeball-home:hover {
      transform: scale(1.12);
      box-shadow: 0 0 14px rgba(102, 252, 241, 0.45);
      border-color: #66FCF1;
    }
    .pokeball-home img {
      display: block;
    }
  `],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PokeballHome {}
