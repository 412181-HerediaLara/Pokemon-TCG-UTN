package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.SuperType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PokemonCardTest {

    @Test
    void getCategory_returnsPokemon() {
        PokemonCard card = new PokemonCard();
        assertEquals(SuperType.POKEMON, card.getCategory());
    }

    @Test
    void allArgsConstructor_createsInstance() {
        List<Attack> attacks = List.of(new Attack("Tackle", 10, "Basic attack", null));
        PokemonCard card = new PokemonCard(
                100,
                List.of("FIRE"),
                "BASIC",
                null,
                attacks,
                List.of("FIRE"),
                1,
                List.of("WATER"),
                List.of("FIGHTING")
        );
        assertEquals(100, card.getHp());
        assertEquals("BASIC", card.getStage());
        assertEquals(1, card.getAttacks().size());
        assertEquals(1, card.getConvertedRetreatCost());
    }

    @Test
    void noArgsConstructor_createsInstance() {
        PokemonCard card = new PokemonCard();
        assertNotNull(card);
        assertEquals(0, card.getHp());
    }
}
