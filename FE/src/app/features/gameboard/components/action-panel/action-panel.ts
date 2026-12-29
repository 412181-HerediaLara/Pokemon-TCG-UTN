import { ChangeDetectionStrategy, Component, input, output, computed } from '@angular/core';
import { TurnPhase, ActionType } from '../../types/gameboard.types';

@Component({
  selector: 'app-action-panel',
  standalone: true,
  templateUrl: './action-panel.html',
  styleUrl: './action-panel.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ActionPanel {
  phase = input<TurnPhase>(TurnPhase.DRAW_CARD);
  isMyTurn = input(false);
  hasEnergyAttached = input(false);
  hasRetreated = input(false);
  hasPlayedSupporter = input(false);
  hasPlayedStadium = input(false);
  canAttack = input(false);
  activePokemonAbilities = input<string[]>([]);

  drawCard = output<void>();
  attack = output<void>();
  endTurn = output<void>();
  onAction = output<{ type: ActionType }>();

  isDrawDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.DRAW_CARD
  );

  isEvolveDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION
  );

  isEnergyDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION || this.hasEnergyAttached()
  );

  isTrainerDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION
  );

  isRetreatDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION || this.hasRetreated()
  );

  isAttackDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.ATTACK_EXECUTION || !this.canAttack()
  );

  isAbilityDisabled = computed(() =>
    !this.isMyTurn() || this.phase() !== TurnPhase.MAIN_ACTION || this.activePokemonAbilities().length === 0
  );

  isEndTurnDisabled = computed(() =>
    !this.isMyTurn() || (this.phase() !== TurnPhase.MAIN_ACTION && this.phase() !== TurnPhase.BETWEEN_TURNS)
  );

  drawTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.DRAW_CARD) return 'Not in draw phase';
    return '';
  });

  evolveTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.MAIN_ACTION) return 'Not in main phase';
    return '';
  });

  energyTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.MAIN_ACTION) return 'Not in main phase';
    if (this.hasEnergyAttached()) return 'Already attached energy this turn';
    return '';
  });

  trainerTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.MAIN_ACTION) return 'Not in main phase';
    return '';
  });

  retreatTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.MAIN_ACTION) return 'Not in main phase';
    if (this.hasRetreated()) return 'Already retreated this turn';
    return '';
  });

  attackTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.ATTACK_EXECUTION) return 'Declare an attack from the field';
    if (!this.canAttack()) return 'Not enough energy';
    return '';
  });

  abilityTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    if (this.phase() !== TurnPhase.MAIN_ACTION) return 'Not in main phase';
    if (this.activePokemonAbilities().length === 0) return 'No abilities available';
    return '';
  });

  endTurnTooltip = computed(() => {
    if (!this.isMyTurn()) return 'Not your turn';
    return '';
  });

  onDrawCard(): void {
    this.drawCard.emit();
  }

  onEvolve(): void {
    this.onAction.emit({ type: 'EVOLVE' });
  }

  onAttachEnergy(): void {
    this.onAction.emit({ type: 'ATTACH_ENERGY' });
  }

  onPlayTrainer(): void {
    this.onAction.emit({ type: 'PLAY_TRAINER' });
  }

  onRetreat(): void {
    this.onAction.emit({ type: 'RETREAT' });
  }

  onAttack(): void {
    this.attack.emit();
    this.onAction.emit({ type: 'ATTACK' });
  }

  onEndTurn(): void {
    this.endTurn.emit();
    this.onAction.emit({ type: 'END_TURN' });
  }

  onUseAbility(): void {
    this.onAction.emit({ type: 'USE_ABILITY' });
  }
}
