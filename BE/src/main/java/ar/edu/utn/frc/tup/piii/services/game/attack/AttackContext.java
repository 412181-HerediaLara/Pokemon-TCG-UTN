package ar.edu.utn.frc.tup.piii.services.game.attack;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AttackContext {

    private final GameStateEntity game;
    private final String userId;

    private String opponentId;
    private ActiveCardEntity attackerActive;
    private ActiveCardEntity defenderActive;
    private AttackEntity attack;
    private DamageResult damageResult;

    private boolean knockoutOccurred;
    private String abortReason;
}
