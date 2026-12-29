import { ChangeDetectionStrategy, Component, signal, computed, inject, OnInit, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TransitionService } from '../../shared/services/transition.service';
import { ApiService, ApiDeck } from '../../shared/services/api.service';
import { StorageService } from '../../shared/services/storage.service';
import { CardExplorer } from './components/card-explorer/card-explorer';
import {
  ValidationBanner,
  type ValidationMessage,
} from './components/validation-banner/validation-banner';
import { DeckRoster } from './components/deck-roster/deck-roster';
import type { Card } from '../../shared/models/card.models';
import { HoloCard } from '../../shared/components/holo-card/holo-card';
import { AudioService } from '../../shared/services/audio.service';
import { PokeballHome } from '../../shared/components/pokeball-home/pokeball-home';
import { TranslatePipe } from '@ngx-translate/core';
import { DeckCodeService } from '../../shared/services/deck-code.service';

const MAX_CARDS = 60;
const MAX_COPIES_PER_CARD = 4;
const DEFAULT_DECK_NAME = 'Construct: Lightning Strike v2';

@Component({
  selector: 'app-deck-builder',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    FormsModule,
    CardExplorer,
    ValidationBanner,
    DeckRoster,
    HoloCard,
    PokeballHome,
    TranslatePipe,
  ],
  host: { class: 'block h-screen' },
  templateUrl: './deck-builder.html',
  styleUrls: ['./deck-builder.css'],
})
export class DeckBuilder implements OnInit {
  private readonly api = inject(ApiService);
  private readonly transition = inject(TransitionService);
  private readonly storage = inject(StorageService);
  private readonly audio = inject(AudioService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly deckCode = inject(DeckCodeService);
  readonly MAX_CARDS = MAX_CARDS;
  readonly MAX_COPIES_PER_CARD = MAX_COPIES_PER_CARD;
  private loopStarted = false;

  // State
  readonly allCards = signal<Card[]>([]);
  readonly cardById = signal<Map<string, Card>>(new Map());
  readonly bySupertype = signal<Record<string, Card[]>>({ POKEMON: [], TRAINER: [], ENERGY: [] });
  readonly decks = signal<ApiDeck[]>([]);
  readonly loadingCards = signal(true);
  readonly loadingDecks = signal(true);
  readonly isSaving = signal(false);
  readonly editingDeckId = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly selectedCards = signal<Card[]>([]);
  readonly deckName = signal(DEFAULT_DECK_NAME);
  readonly searchQuery = signal('');
  readonly typeFilter = signal('ALL');
  readonly stageFilter = signal('ALL');
  readonly viewedCard = signal<Card | null>(null);

  // Computed — single-pass validation
  readonly validation = computed(() => {
    const selected = this.selectedCards();
    let pokemon = 0,
      energy = 0,
      trainer = 0;
    let basicCount = 0,
      aceSpecCount = 0;
    let cardCount = selected.length;
    const copies: Record<string, number> = {};
    const violations: string[] = [];

    for (const c of selected) {
      copies[c.id] = (copies[c.id] ?? 0) + 1;
      if (c.supertype === 'POKEMON') {
        pokemon++;
        if (c.stage === 'BASIC') basicCount++;
      } else if (c.supertype === 'ENERGY') energy++;
      else if (c.supertype === 'TRAINER') trainer++;
      if (c.effectType === 'ACE SPEC' || c.text?.toUpperCase().includes('ACE SPEC')) aceSpecCount++;
    }

    for (const [cardId, count] of Object.entries(copies)) {
      if (count > MAX_COPIES_PER_CARD) {
        const card = this.cardById().get(cardId);
        if (!card || !this.isBasicEnergy(card)) {
          violations.push(`${card?.name || cardId}: ${count}/${MAX_COPIES_PER_CARD} copies`);
        }
      }
    }

    return { cardCount, pokemon, energy, trainer, basicCount, aceSpecCount, copies, violations };
  });

  readonly cardCopies = computed(() => this.validation().copies);
  readonly cardCount = computed(() => this.validation().cardCount);
  readonly pokemonCount = computed(() => this.validation().pokemon);
  readonly energyCount = computed(() => this.validation().energy);
  readonly trainerCount = computed(() => this.validation().trainer);

  readonly validationMessages = computed<ValidationMessage[]>(() => {
    const v = this.validation();
    const messages: ValidationMessage[] = [
      {
        msg: `Deck must contain exactly ${MAX_CARDS} cards (Currently ${v.cardCount}).`,
        valid: v.cardCount === MAX_CARDS,
      },
      { msg: 'Missing a Basic Pokémon.', valid: v.basicCount > 0 },
      {
        msg: `Maximum 1 ACE SPEC card allowed (Currently ${v.aceSpecCount}).`,
        valid: v.aceSpecCount <= 1,
      },
    ];
    for (const violation of v.violations) {
      messages.push({
        msg: `Maximum ${MAX_COPIES_PER_CARD} copies of a card: ${violation}`,
        valid: false,
      });
    }
    return messages;
  });

  readonly canSave = computed(() => this.validationMessages().every((m) => m.valid));

  readonly filteredCards = computed(() => {
    const q = this.searchQuery().toLowerCase().trim();
    const type = this.typeFilter();
    const stage = this.stageFilter();

    const pool = type !== 'ALL' ? (this.bySupertype()[type] ?? []) : this.allCards();
    return pool.filter((c) => {
      if (stage !== 'ALL' && c.supertype === 'POKEMON' && c.stage !== stage) return false;
      if (q && !c.nameLower.includes(q)) return false;
      return true;
    });
  });

  ngOnInit(): void {
    this.#loadCards();
    this.#loadDecks();
    this.#setupAmbientAudio();
  }

  #loadCards(): void {
    this.loadingCards.set(true);
    this.api.getAllCardsMapped().subscribe({
      next: (cards) => {
        this.allCards.set(cards);

        const byId = new Map<string, Card>();
        const byType: Record<string, Card[]> = { POKEMON: [], TRAINER: [], ENERGY: [] };
        for (const c of cards) {
          byId.set(c.id, c);
          byType[c.supertype]?.push(c);
        }
        this.cardById.set(byId);
        this.bySupertype.set(byType);

        this.loadingCards.set(false);
      },
      error: () => this.loadingCards.set(false),
    });
  }

  #loadDecks(): void {
    this.loadingDecks.set(true);
    this.api.getDecks(this.storage.userId()).subscribe({
      next: (decks) => {
        this.decks.set(decks);
        this.loadingDecks.set(false);
      },
      error: () => this.loadingDecks.set(false),
    });
  }

  addCard(card: Card): void {
    if (this.cardCount() >= MAX_CARDS) return;
    if (!this.isBasicEnergy(card) && (this.cardCopies()[card.id] ?? 0) >= MAX_COPIES_PER_CARD) return;
    this.selectedCards.update((list) => [...list, card]);
    this.audio.playSound('buttonCard.mp3');
  }

  private readonly BASIC_ENERGY_TYPES = new Set(['WATER', 'FIRE', 'GRASS', 'LIGHTNING', 'ELECTRIC', 'PSYCHIC', 'FIGHTING', 'METAL', 'DARK', 'DARKNESS', 'FAIRY']);
  private readonly BASIC_ENERGY_KEYWORDS = ['fire', 'water', 'grass', 'lightning', 'electric', 'psychic', 'fighting', 'metal', 'darkness', 'dark', 'fairy'];

  isBasicEnergy(card: Card | undefined): boolean {
    if (!card) return false;
    if (card.supertype !== 'ENERGY') return false;
    if (card.energyType && this.BASIC_ENERGY_TYPES.has(card.energyType.toUpperCase())) return true;
    const nameLower = card.name.toLowerCase();
    return this.BASIC_ENERGY_KEYWORDS.some(kw => nameLower.includes(kw));
  }

  #setupAmbientAudio(): void {
    const onInteraction = () => {
      if (!this.loopStarted) {
        this.audio.playPokeCenterSound('PokémonCenter.mp3', 0.2);
        this.loopStarted = true;
        document.removeEventListener('click', onInteraction);
      }
    };
    document.addEventListener('click', onInteraction);
    this.destroyRef.onDestroy(() => {
      document.removeEventListener('click', onInteraction);
      this.audio.stopPokeCenterSound();
    });
  }

  removeCard(card: Card): void {
    this.selectedCards.update((list) => {
      const idx = list.findIndex((c) => c.id === card.id);
      this.audio.playSound('buttonCard.mp3');
      return idx < 0 ? list : list.filter((_, i) => i !== idx);
    });
  }

  onDeckSelect(id: string): void {
    if (!id) return;
    const deck = this.decks().find((d) => d.id === id);
    if (deck) this.editDeck(deck);
  }

  clearDeck(): void {
    if (confirm('Are you sure you want to clear all cards from the deck?')) {
      this.selectedCards.set([]);
      this.audio.playSound('buttonCard.mp3');
    }
  }

  validateDeckName(): void {
    const newName = this.deckName().trim();
    if (!newName) {
      this.deckName.set('Unnamed Deck');
    } else {
      this.deckName.set(newName);
    }
  }

  async saveDeck(): Promise<void> {
    if (!this.canSave() || this.isSaving()) return;
    const deckNameRaw = this.deckName().trim();
    if (!deckNameRaw) {
      this.successMessage.set('Deck name cannot be empty.');
      setTimeout(() => this.successMessage.set(null), 3000);
      return;
    }

    const userId = this.storage.userId();
    this.isSaving.set(true);
    this.successMessage.set(null);

    this.api.getDecks(userId).subscribe({
      next: (decks) => {
        const isEditing = !!this.editingDeckId();
        const currentDeckId = this.editingDeckId();

        const existingWithSameName = decks.find(
          (d) => d.name === deckNameRaw && d.userId === userId,
        );

        if (existingWithSameName && (!isEditing || existingWithSameName.id !== currentDeckId)) {
          this.isSaving.set(false);
          this.successMessage.set(
            `A deck named "${deckNameRaw}" already exists. Please choose a different name.`,
          );
          setTimeout(() => this.successMessage.set(null), 3000);
          return;
        }

        const dto = {
          name: deckNameRaw,
          userId: userId,
          staticCardIds: this.selectedCards().map((c) => c.id),
        };

        let save$;
        if (isEditing) {
          save$ = this.api.updateDeck(currentDeckId!, dto);
        } else if (existingWithSameName) {
          save$ = this.api.updateDeck(existingWithSameName.id, dto);
        } else {
          save$ = this.api.createDeck(dto);
        }

        save$.subscribe({
          next: (savedDeck) => {
            this.isSaving.set(false);
            this.successMessage.set('Deck saved successfully! ✓');
            setTimeout(() => this.successMessage.set(null), 3000);
            this.api.invalidateDecksCache();
            this.#loadDecks();
            if (!isEditing && !existingWithSameName) {
              this.editingDeckId.set(savedDeck.id);
            }
          },
          error: (err) => {
            console.error(err);
            this.isSaving.set(false);
            this.successMessage.set('Error saving deck. Please try again.');
            setTimeout(() => this.successMessage.set(null), 3000);
          },
        });
      },
      error: (err) => {
        console.error(err);
        this.isSaving.set(false);
        this.successMessage.set('Could not verify existing decks.');
        setTimeout(() => this.successMessage.set(null), 3000);
      },
    });
  }

  private editDeck(deck: ApiDeck): void {
    this.editingDeckId.set(deck.id);
    this.deckName.set(deck.name);
    const byId = this.cardById();
    const cards = deck.staticCardIds.map((id) => byId.get(id)).filter((c): c is Card => !!c);
    this.selectedCards.set(cards);
    this.successMessage.set(null);
  }

  createNewDeck(): void {
    this.selectedCards.set([]);
    this.editingDeckId.set(null);
    this.deckName.set(DEFAULT_DECK_NAME);
    this.searchQuery.set('');
    this.typeFilter.set('ALL');
    this.stageFilter.set('ALL');
    this.successMessage.set(null);
  }

  // ─── Nuevos métodos: Exportar / Importar código ──────────────────────

  /** Exporta el mazo actual a un código compartible */
  exportDeckCode(): void {
    const ids = this.selectedCards().map((c) => c.id);
    if (ids.length === 0) {
      this.successMessage.set('Deck is empty. Add some cards first.');
      setTimeout(() => this.successMessage.set(null), 3000);
      return;
    }
    const code = this.deckCode.exportDeck(ids);
    // Copiar al portapapeles si es posible
    if (navigator.clipboard) {
      navigator.clipboard.writeText(code).then(() => {
        this.successMessage.set('Deck code copied to clipboard!');
        setTimeout(() => this.successMessage.set(null), 3000);
      }).catch(() => {
        // Fallback: mostrar en un alert/prompt
        prompt('Deck code (copy manually):', code);
      });
    } else {
      prompt('Deck code (copy manually):', code);
    }
  }

  /** Importa un código y reemplaza el mazo actual */
  importDeckCode(): void {
    const code = prompt('Paste the deck code:');
    if (!code) return;

    try {
      const ids = this.deckCode.importDeck(code);
      const byId = this.cardById();
      const cards = ids
        .map((id) => byId.get(id))
        .filter((c): c is Card => !!c);

      if (cards.length === 0) {
        this.successMessage.set('No valid cards found in the code.');
        setTimeout(() => this.successMessage.set(null), 3000);
        return;
      }

      // Reemplazar el mazo actual (limpiar y añadir)
      this.selectedCards.set(cards);
      this.successMessage.set(`Imported ${cards.length} cards successfully!`);
      setTimeout(() => this.successMessage.set(null), 3000);
      this.audio.playSound('buttonCard.mp3');
    } catch (e) {
      this.successMessage.set('Invalid deck code. Please check and try again.');
      setTimeout(() => this.successMessage.set(null), 3000);
    }
  }

  closeCardDetail(): void {
    this.viewedCard.set(null);
  }

  openCardDetail(card: Card): void {
    this.audio.playSound('CardSound.mp3', 0.5);
    this.viewedCard.set(card);
  }

  goBack(): void {
    this.transition.returnToMenu();
  }

  fmtWeakness(card: Card): string {
    if (card.weaknesses?.[0]) return `${card.weaknesses[0].type} ${card.weaknesses[0].value}`;
    return '—';
  }

  fmtResistance(card: Card): string {
    if (card.resistances?.[0]) return `${card.resistances[0].type} ${card.resistances[0].value}`;
    return '—';
  }

  copyCount(cardId: string): number {
    return this.cardCopies()[cardId] ?? 0;
  }

  cardGradient(card: Card): string {
    switch (card.supertype) {
      case 'POKEMON':
        return 'linear-gradient(145deg, #1a1a2e, #2d1b3d, #1a1a2e)';
      case 'TRAINER':
        return 'linear-gradient(145deg, #0d1b2a, #1b2838, #0d1b2a)';
      case 'ENERGY':
        return 'linear-gradient(145deg, #0a1929, #0d2b45, #0a1929)';
      default:
        return 'linear-gradient(145deg, #1F2833, #0B0C10)';
    }
  }
}
