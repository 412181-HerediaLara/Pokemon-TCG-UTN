package ar.edu.utn.frc.tup.piii.repositories.cache;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class CardCacheManager {

    private Cache<String, CardEntity> cache;

    @PostConstruct
    public void init() {
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(12, TimeUnit.HOURS)
                .maximumSize(10_000)
                .recordStats()
                .build();
    }

    public CardEntity getCard(String id) {
        return cache.getIfPresent(id);
    }

    public void putCard(String id, CardEntity card) {
        cache.put(id, card);
    }

    public void putAll(java.util.Map<String, CardEntity> cards) {
        cache.putAll(cards);
    }

    public void invalidate(String id) {
        cache.invalidate(id);
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public long estimatedSize() {
        return cache.estimatedSize();
    }

    public Cache<String, CardEntity> getNativeCache() {
        return cache;
    }
}
