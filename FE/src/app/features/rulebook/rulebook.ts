
import {Component, signal, input, ChangeDetectionStrategy} from '@angular/core';
import { RulesContent } from '../../shared/models/menu.models';
import { TranslatePipe } from '@ngx-translate/core';
import { RuleCategoryMenuComponent } from './components/rule-category-menu/rule-category-menu';
import { BasicRulesComponent } from './components/basic-rules/basic-rules';
import { GameSetupComponent } from './components/game-setup/game-setup';
import { CardTypesComponent } from './components/card-types/card-types';
import { TurnPhasesComponent } from './components/turn-phases/turn-phases';
import { BattleDamageComponent } from './components/battle-damage/battle-damage';
import { SpecialConditionsComponent } from './components/special-conditions/special-conditions';
import { FaqComponent } from './components/faq/faq';
import { PokeballHome } from '../../shared/components/pokeball-home/pokeball-home';

@Component({
  selector: 'app-rulebook',
  imports: [
    RuleCategoryMenuComponent,
    BasicRulesComponent,
    GameSetupComponent,
    CardTypesComponent,
    TurnPhasesComponent,
    BattleDamageComponent,
    SpecialConditionsComponent,
    FaqComponent,
    PokeballHome,
    TranslatePipe,
  ],
  templateUrl: './rulebook.html',
  styleUrl: './rulebook.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Rulebook {
  selectedCategory = signal<string>('basic-rules');
  readonly data = input<RulesContent>({ sections: [] });

  private readonly expandedIndex = signal<number>(0);

  isExpanded(i: number): boolean {
    return this.expandedIndex() === i;
  }

  toggleSection(i: number): void {
    this.expandedIndex.update(curr => (curr === i ? -1 : i));
  }

}
