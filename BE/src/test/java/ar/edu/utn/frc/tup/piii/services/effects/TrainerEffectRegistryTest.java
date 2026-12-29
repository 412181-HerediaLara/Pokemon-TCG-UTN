package ar.edu.utn.frc.tup.piii.services.effects;

import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.exceptions.InvalidMoveException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TrainerEffectRegistryTest {

    @Mock
    private ItemEffectStrategy itemEffectStrategy;
    @Mock
    private SupporterEffectStrategy supporterEffectStrategy;
    @Mock
    private StadiumEffectStrategy stadiumEffectStrategy;

    private TrainerEffectRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new TrainerEffectRegistry(itemEffectStrategy, supporterEffectStrategy, stadiumEffectStrategy);
    }

    @Test
    void resolves_ITEM_toItemEffectStrategy() {
        CardDTO cardDto = CardDTO.builder().id("test-item").effectType("ITEM").build();
        TrainerEffectStrategy strategy = registry.getStrategy(cardDto);
        assertSame(itemEffectStrategy, strategy);
    }

    @Test
    void resolves_SUPPORTER_toSupporterEffectStrategy() {
        CardDTO cardDto = CardDTO.builder().id("test-supporter").effectType("SUPPORTER").build();
        TrainerEffectStrategy strategy = registry.getStrategy(cardDto);
        assertSame(supporterEffectStrategy, strategy);
    }

    @Test
    void resolves_STADIUM_toStadiumEffectStrategy() {
        CardDTO cardDto = CardDTO.builder().id("test-stadium").effectType("STADIUM").build();
        TrainerEffectStrategy strategy = registry.getStrategy(cardDto);
        assertSame(stadiumEffectStrategy, strategy);
    }

    @Test
    void unknownType_throwsException() {
        CardDTO cardDto = CardDTO.builder().id("test-ace-spec").effectType("ACE_SPEC").build();
        assertThrows(InvalidMoveException.class, () -> registry.getStrategy(cardDto));
    }
}
