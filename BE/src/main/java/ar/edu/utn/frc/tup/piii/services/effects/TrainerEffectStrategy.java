package ar.edu.utn.frc.tup.piii.services.effects;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;

public interface TrainerEffectStrategy {
    void apply(GameStateEntity game, PlayerStateEntity player, ActiveCardEntity card, CardDTO cardDef);
}
