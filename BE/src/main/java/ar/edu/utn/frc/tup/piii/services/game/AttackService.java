package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.services.game.attack.AttackPipeline;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttackService {

    private final AttackPipeline attackPipeline;

    public AttackService(AttackPipeline attackPipeline) {
        this.attackPipeline = attackPipeline;
    }

    @Transactional
    public GameStateDTO executeAttack(GameStateEntity game, String userId, int attackIndex) {
        return attackPipeline.executeFull(game, userId, attackIndex);
    }
}
