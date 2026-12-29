package ar.edu.utn.frc.tup.piii.services.effects;

import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class TrainerEffectRegistry {

    private final Map<TrainerEffectType, TrainerEffectStrategy> defaults;
    private final Map<String, TrainerEffectStrategy> cardSpecific;

    public TrainerEffectRegistry(ItemEffectStrategy itemStrategy,
                                 SupporterEffectStrategy supporterStrategy,
                                 StadiumEffectStrategy stadiumStrategy) {
        this.defaults = Map.of(
                TrainerEffectType.ITEM, itemStrategy,
                TrainerEffectType.SUPPORTER, supporterStrategy,
                TrainerEffectType.STADIUM, stadiumStrategy
        );
        this.cardSpecific = new HashMap<>();
    }

    public TrainerEffectStrategy getStrategy(CardDTO cardDef) {
        TrainerEffectStrategy specific = cardSpecific.get(cardDef.getId());
        if (specific != null) {
            return specific;
        }

        String effectTypeStr = cardDef.getEffectType();
        if (effectTypeStr == null) {
            throw new InvalidMoveException(
                    "Trainer card has no effect type: " + cardDef.getId());
        }

        TrainerEffectType effectType = TrainerEffectType.valueOf(effectTypeStr.toUpperCase());
        TrainerEffectStrategy strategy = defaults.get(effectType);
        if (strategy == null) {
            throw new InvalidMoveException(
                    "No strategy registered for trainer effect: " + effectType);
        }
        return strategy;
    }
}
