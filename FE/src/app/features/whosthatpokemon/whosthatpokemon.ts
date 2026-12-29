import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { PokemonApiService, PokemonListItem } from './services/pokemon-api.service';
import { PrettifyNamePipe } from './pipes/prettify-name.pipe';
import { PokeballHome } from '../../shared/components/pokeball-home/pokeball-home';
import { TranslatePipe } from '@ngx-translate/core';

const OPTION_AMOUNT = 4;
const PKMN_TOTAL = 802;
const QUESTION_AMOUNT = 10;

@Component({
  selector: 'app-whosthatpokemon',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [PrettifyNamePipe, PokeballHome, TranslatePipe],
  templateUrl: './whosthatpokemon.html',
  styleUrl: './whosthatpokemon.css',
})
export class WhosThatPokemon implements OnInit {
  private readonly api = inject(PokemonApiService);

  readonly pokemon = signal<PokemonListItem[]>([]);
  readonly pkmnAmount = signal(PKMN_TOTAL);
  readonly score = signal(0);
  readonly question = signal(0);
  readonly questionAmount = QUESTION_AMOUNT;
  readonly answer = signal<PokemonListItem | null>(null);
  readonly selected = signal<{ name?: string; index?: number }>({});
  readonly options = signal<PokemonListItem[]>([]);
  readonly isPlaying = signal(false);
  readonly isDone = signal(false);
  readonly isChecked = signal(false);
  readonly trainerHovered = signal<string | null>(null);

  readonly hasSelection = computed(() => Object.keys(this.selected()).length > 0);

  readonly classic = computed(() => this.pkmnAmount() <= 151);

  readonly image = computed(() => {
    const ans = this.answer();
    if (!ans) return '';
    const variant = this.classic() ? 'redblue' : 'sunmoon';
    const match = ans.url.match(/\/(\d+)/);
    const number = match?.[1] ?? '1';
    return `https://raw.githubusercontent.com/tiffachoo/pokesprites/master/pokemon/${variant}/${number}.png`;
  });

  ngOnInit(): void {
    const cached = localStorage.getItem('pokeList');
    if (cached) {
      try {
        this.pokemon.set(JSON.parse(cached));
      } catch {
        this.fetchList();
      }
    } else {
      this.fetchList();
    }
  }

  private fetchList(): void {
    this.api.getPokemonList().subscribe(list => {
      this.pokemon.set(list);
      localStorage.setItem('pokeList', JSON.stringify(list));
    });
  }

  startGame(val: number): void {
    this.question.set(0);
    this.score.set(0);
    this.isPlaying.set(true);
    this.pkmnAmount.set(val || PKMN_TOTAL);
    this.getNextQuestion();
  }

  getNextQuestion(): void {
    this.question.update(q => q + 1);
    this.resetAnswer();

    if (this.question() <= this.questionAmount) {
      const pool = [...this.pokemon()];
      const opts: PokemonListItem[] = [];

      for (let i = 1; i <= OPTION_AMOUNT; i++) {
        const idx = this.getRandomPokemon(i, pool);
        const removed = pool.splice(idx, 1)[0];
        if (i === 1) {
          this.answer.set(removed);
        } else {
          opts.push(removed);
        }
      }

      const pos = Math.floor(Math.random() * OPTION_AMOUNT);
      opts.splice(pos, 0, this.answer()!);
      this.options.set(opts);
    } else {
      this.isPlaying.set(false);
      this.isDone.set(true);
      this.resetAnswer();
    }
  }

  selectAnswer(name: string, index: number): void {
    if (!this.isChecked()) {
      this.selected.set({ name, index });
    }
  }

  checkAnswer(): void {
    this.isChecked.set(true);
    if (this.selected().name === this.answer()?.name) {
      this.score.update(s => s + 10);
    }
  }

  private getRandomPokemon(index: number, pool: PokemonListItem[]): number {
    const diff = (this.question() - 1) * 4 + index;
    const max = this.pkmnAmount() + 1 - diff;
    if (max <= 0 || pool.length <= 1) return 0;
    return Math.floor(Math.random() * Math.min(max, pool.length));
  }

  resetAnswer(): void {
    this.options.set([]);
    this.selected.set({});
    this.answer.set(null);
    this.isChecked.set(false);
  }

  restartGame(): void {
    this.isDone.set(false);
  }

  trainerHover(val?: string): void {
    this.trainerHovered.set(val ?? null);
  }
}
