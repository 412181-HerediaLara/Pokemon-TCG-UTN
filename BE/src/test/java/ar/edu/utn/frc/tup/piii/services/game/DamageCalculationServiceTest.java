package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.domains.entities.ActiveCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.CardState;
import ar.edu.utn.frc.tup.piii.domains.model.DamageResult;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.services.card.CardService;
import ar.edu.utn.frc.tup.piii.services.game.damage.DamageModifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DamageCalculationServiceTest {

    @Mock
    private CardService cardService;

    private DamageCalculationService damageCalculationService;

    private DamageCalculationService stepService;
    private ActiveCardEntity attacker;
    private ActiveCardEntity defender;
    private AttackEntity attack;
    private ActiveCardEntity stepAttacker;
    private ActiveCardEntity stepDefender;
    private AttackEntity stepAttack;

    @BeforeEach
    void setUp() {
        damageCalculationService = new DamageCalculationService(cardService);

        attacker = new ActiveCardEntity();
        attacker.setInstanceId("attacker-1");
        attacker.setStaticCardId("base1-4");
        attacker.setAttachedEnergyCount(2);
        attacker.setStatusConditions(List.of(CardState.BURNED));

        defender = new ActiveCardEntity();
        defender.setInstanceId("defender-1");
        defender.setStaticCardId("base1-1");
        defender.setDamageCounters(0);

        attack = new AttackEntity();
        attack.setName("Ember");
        attack.setBaseDamage(30);
        attack.setText("");
        attack.setEnergyCost(Map.of("FIRE", 1, "COLORLESS", 1));

        stepService = new DamageCalculationService(cardService);

        stepAttacker = new ActiveCardEntity();
        stepAttacker.setStaticCardId("att1");
        stepAttacker.setAttachedEnergyCount(3);

        stepDefender = new ActiveCardEntity();
        stepDefender.setStaticCardId("def1");
        stepDefender.setAttachedEnergyCount(1);

        stepAttack = new AttackEntity();
        stepAttack.setName("Tackle");
        stepAttack.setBaseDamage(40);

        CardDTO attCard = CardDTO.builder().id("att1").types(List.of("COLORLESS")).build();
        CardDTO defCard = CardDTO.builder().id("def1").types(List.of("WATER")).build();
        lenient().when(cardService.getCardById("att1")).thenReturn(Optional.of(attCard));
        lenient().when(cardService.getCardById("def1")).thenReturn(Optional.of(defCard));
    }

    private void mockCardTypes(String attackerType, String defenderType,
                               List<String> defenderResistances) {
        CardDTO attackerCard = new CardDTO();
        attackerCard.setId(attacker.getStaticCardId());
        attackerCard.setTypes(attackerType != null ? List.of(attackerType) : List.of());

        CardDTO defenderCard = new CardDTO();
        defenderCard.setId(defender.getStaticCardId());
        defenderCard.setTypes(defenderType != null ? List.of(defenderType) : List.of());
        defenderCard.setResistances(defenderResistances);

        lenient().when(cardService.getCardById(attacker.getStaticCardId()))
                .thenReturn(Optional.of(attackerCard));
        lenient().when(cardService.getCardById(defender.getStaticCardId()))
                .thenReturn(Optional.of(defenderCard));
    }

    @Test
    void calculateDamage_baseDamageOnly() {
        mockCardTypes("FIRE", "PSYCHIC", List.of());
        DamageResult result = damageCalculationService.calculateDamage(attacker, defender, attack);

        assertEquals(30, result.getBaseDamage());
        assertEquals(30, result.getFinalDamage());
        assertEquals(3, result.getDamageCounters());
        assertEquals(0, result.getWeaknessModifier());
        assertEquals(0, result.getResistanceModifier());
    }

    @Test
    void calculateDamage_withWeakness() {
        mockCardTypes("FIRE", "GRASS", List.of());
        CardDTO defenderCard = CardDTO.builder()
                .id(defender.getStaticCardId())
                .types(List.of("GRASS"))
                .weaknesses(List.of("FIRE:x2"))
                .build();
        lenient().when(cardService.getCardById(defender.getStaticCardId()))
                .thenReturn(Optional.of(defenderCard));

        DamageResult result = damageCalculationService.calculateDamage(attacker, defender, attack);

        assertEquals(30, result.getBaseDamage());
        assertEquals(60, result.getFinalDamage());
        assertEquals(6, result.getDamageCounters());
    }

    @Test
    void step1_baseDamageOnly() {
        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(40, result.getFinalDamage());
        assertEquals(4, result.getDamageCounters());
        assertEquals(0, result.getAttackerModifier());
        assertEquals(0, result.getDefenderModifier());
    }

    @Test
    void step2_attackerModifierIncreasesDamage() {
        DamageModifier plus20 = (d, at, df, ak) -> d + 20;
        stepService.setAttackerModifiers(List.of(plus20));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(20, result.getAttackerModifier());
        assertEquals(60, result.getFinalDamage());
        assertEquals(6, result.getDamageCounters());
    }

    @Test
    void calculateDamage_withResistance() {
        mockCardTypes("FIRE", "WATER", List.of("FIRE: -20"));
        DamageResult result = damageCalculationService.calculateDamage(attacker, defender, attack);

        assertEquals(10, result.getFinalDamage());
        assertEquals(1, result.getDamageCounters());
    }

    @Test
    void calculateDamage_withWeaknessAndResistance() {
        mockCardTypes("GRASS", "WATER", List.of("GRASS: -20"));
        CardDTO defenderCard = CardDTO.builder()
                .id(defender.getStaticCardId())
                .types(List.of("WATER"))
                .weaknesses(List.of("GRASS:x2"))
                .resistances(List.of("GRASS:-20"))
                .build();
        lenient().when(cardService.getCardById(defender.getStaticCardId()))
                .thenReturn(Optional.of(defenderCard));

        DamageResult result = damageCalculationService.calculateDamage(attacker, defender, attack);

        assertEquals(30, result.getBaseDamage());
        assertEquals(40, result.getFinalDamage());
    }

    @Test
    void calculateDamage_minimumZeroDamage() {
        mockCardTypes("FIRE", "WATER", List.of("FIRE: -100"));
        DamageResult result = damageCalculationService.calculateDamage(attacker, defender, attack);

        assertEquals(0, result.getFinalDamage());
        assertEquals(0, result.getDamageCounters());
    }

    @Test
    void calculateDamage_nullAttacker_throwsException() {
        assertThrows(NullPointerException.class,
                () -> damageCalculationService.calculateDamage(null, defender, attack));
    }

    @Test
    void calculateDamage_nullDefender_throwsException() {
        assertThrows(NullPointerException.class,
                () -> damageCalculationService.calculateDamage(attacker, null, attack));
    }

    @Test
    void calculateDamage_nullAttack_throwsException() {
        assertThrows(NullPointerException.class,
                () -> damageCalculationService.calculateDamage(attacker, defender, null));
    }

    @Test
    void step3_weaknessMultipliesDamage() {
        CardDTO defWeak = CardDTO.builder().id("def1")
                .types(List.of("WATER"))
                .weaknesses(List.of("COLORLESS:x2")).build();
        when(cardService.getCardById("def1")).thenReturn(Optional.of(defWeak));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(40, result.getWeaknessModifier());
        assertEquals(80, result.getFinalDamage());
        assertEquals(8, result.getDamageCounters());
    }

    @Test
    void step4_resistanceReducesDamage() {
        CardDTO defRes = CardDTO.builder().id("def1")
                .types(List.of("WATER"))
                .resistances(List.of("COLORLESS:-20")).build();
        when(cardService.getCardById("def1")).thenReturn(Optional.of(defRes));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(20, result.getResistanceModifier());
        assertEquals(20, result.getFinalDamage());
        assertEquals(2, result.getDamageCounters());
    }

    @Test
    void step5_defenderModifierReducesDamage() {
        DamageModifier minus10 = (d, at, df, ak) -> Math.max(0, d - 10);
        stepService.setDefenderModifiers(List.of(minus10));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(10, result.getDefenderModifier());
        assertEquals(30, result.getFinalDamage());
        assertEquals(3, result.getDamageCounters());
    }

    @Test
    void step6_minimumZero() {
        stepAttack.setBaseDamage(10);
        CardDTO defRes = CardDTO.builder().id("def1")
                .types(List.of("WATER"))
                .resistances(List.of("COLORLESS:-20")).build();
        when(cardService.getCardById("def1")).thenReturn(Optional.of(defRes));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(10, result.getBaseDamage());
        assertEquals(20, result.getResistanceModifier());
        assertEquals(0, result.getFinalDamage());
        assertEquals(0, result.getDamageCounters());
    }

    @Test
    void correctOrder_attackerModThenWeaknessThenResistanceThenDefenderMod() {
        DamageModifier plus20 = (d, at, df, ak) -> d + 20;
        stepService.setAttackerModifiers(List.of(plus20));
        DamageModifier minus10 = (d, at, df, ak) -> Math.max(0, d - 10);
        stepService.setDefenderModifiers(List.of(minus10));

        CardDTO defBoth = CardDTO.builder().id("def1")
                .types(List.of("WATER"))
                .weaknesses(List.of("COLORLESS:x2"))
                .resistances(List.of("COLORLESS:-20")).build();
        when(cardService.getCardById("def1")).thenReturn(Optional.of(defBoth));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        // Order: base(40) + attMod(20) = 60, x2(weakness) = 120, -20(resist) = 100, -10(defMod) = 90
        assertEquals(40, result.getBaseDamage());
        assertEquals(20, result.getAttackerModifier());
        assertEquals(60, result.getWeaknessModifier());
        assertEquals(20, result.getResistanceModifier());
        assertEquals(10, result.getDefenderModifier());
        assertEquals(90, result.getFinalDamage());
        assertEquals(9, result.getDamageCounters());
    }

    @Test
    void attackerModifierCanBeNegative() {
        DamageModifier minus5 = (d, at, df, ak) -> d - 5;
        stepService.setAttackerModifiers(List.of(minus5));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        assertEquals(40, result.getBaseDamage());
        assertEquals(-5, result.getAttackerModifier());
        assertEquals(35, result.getFinalDamage());
    }

    @Test
    void multipleAttackerModifiersAreAppliedInOrder() {
        DamageModifier plus20 = (d, at, df, ak) -> d + 20;
        DamageModifier doubleIt = (d, at, df, ak) -> d * 2;
        stepService.setAttackerModifiers(List.of(plus20, doubleIt));

        DamageResult result = stepService.calculateDamage(stepAttacker, stepDefender, stepAttack);

        // Order: base(40) + 20 = 60, x2 = 120
        assertEquals(40, result.getBaseDamage());
        assertEquals(80, result.getAttackerModifier());
        assertEquals(120, result.getFinalDamage());
        assertEquals(12, result.getDamageCounters());
    }
}
