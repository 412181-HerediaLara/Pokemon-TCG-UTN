package ar.edu.utn.frc.tup.piii.services.game.damage;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;

@FunctionalInterface
public interface DamageModifier {
    int modify(int currentDamage, ActiveCardEntity attacker,
               ActiveCardEntity defender, AttackEntity attack);
}

