package ar.edu.utn.frc.tup.piii.services.effects;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PlayerStateEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardZone;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import org.springframework.stereotype.Component;

@Component
public class StadiumEffectStrategy implements TrainerEffectStrategy {

    @Override
    public void apply(GameStateEntity game, PlayerStateEntity player, ActiveCardEntity card, CardDTO cardDef) {
        ActiveCardEntity currentStadium = game.getActiveStadium();
        if (currentStadium != null) {
            currentStadium.setZone(CardZone.DISCARD);
            player.getDiscardPile().add(currentStadium.getStaticCardId());
        }
        card.setZone(CardZone.STADIUM);
        game.setActiveStadium(card);
    }
}
