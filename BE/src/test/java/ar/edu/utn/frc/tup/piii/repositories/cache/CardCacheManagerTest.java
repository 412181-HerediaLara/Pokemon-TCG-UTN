package ar.edu.utn.frc.tup.piii.repositories.cache;

import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CardCacheManagerTest {

    private CardCacheManager cache;

    @BeforeEach
    void setUp() {
        cache = new CardCacheManager();
        cache.init();
    }

    @Test
    void putAndGet_returnsCard() {
        PokemonCardEntity card = new PokemonCardEntity();
        card.setId("card-1");
        cache.putCard("card-1", card);
        assertEquals(card, cache.getCard("card-1"));
    }

    @Test
    void getCard_notPresent_returnsNull() {
        assertNull(cache.getCard("missing"));
    }

    @Test
    void putAll_andRetrieve() {
        PokemonCardEntity c1 = new PokemonCardEntity();
        c1.setId("a");
        PokemonCardEntity c2 = new PokemonCardEntity();
        c2.setId("b");
        cache.putAll(Map.of("a", c1, "b", c2));
        assertEquals(c1, cache.getCard("a"));
        assertEquals(c2, cache.getCard("b"));
    }

    @Test
    void invalidate_removesCard() {
        PokemonCardEntity card = new PokemonCardEntity();
        cache.putCard("x", card);
        cache.invalidate("x");
        assertNull(cache.getCard("x"));
    }

    @Test
    void invalidateAll_clearsCache() {
        cache.putCard("a", new PokemonCardEntity());
        cache.putCard("b", new PokemonCardEntity());
        cache.invalidateAll();
        assertNull(cache.getCard("a"));
        assertNull(cache.getCard("b"));
    }

    @Test
    void estimatedSize_afterPut() {
        cache.putCard("z", new PokemonCardEntity());
        assertTrue(cache.estimatedSize() >= 0);
    }

    @Test
    void getNativeCache_notNull() {
        assertNotNull(cache.getNativeCache());
    }
}
