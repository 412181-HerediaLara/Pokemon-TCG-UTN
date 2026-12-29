package ar.edu.utn.frc.tup.piii.services.card;

import ar.edu.utn.frc.tup.piii.domains.entities.*;
import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import ar.edu.utn.frc.tup.piii.dtos.external.CardCatalogEntry;
import ar.edu.utn.frc.tup.piii.dtos.external.CardCatalogResponse;
import ar.edu.utn.frc.tup.piii.repositories.cache.CardCacheManager;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.text.Normalizer;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CardSyncService {

    private static final String API_URL = "https://api.pokemontcg.io/v2/cards";
    private static final String SET_FILTER = "set.id:xy1";
    private static final int PAGE_SIZE = 250;

    private final RestTemplate restTemplate;
    private final CardRepository cardRepository;
    private final CardCacheManager cardCacheManager;

    @Value("${app.card-sync.enabled:true}")
    private boolean syncEnabled;

    public CardSyncService(RestTemplate restTemplate, CardRepository cardRepository, CardCacheManager cardCacheManager) {
        this.restTemplate = restTemplate;
        this.cardRepository = cardRepository;
        this.cardCacheManager = cardCacheManager;
    }

    @Async("catalogSyncExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void syncCatalog() {
        if (!syncEnabled) {
            log.info("Card catalog sync disabled via app.card-sync.enabled=false");
            return;
        }
        log.info("Starting card catalog sync from {}", API_URL);
        int page = 1;
        int totalFetched = 0;
        int maxRetries = 3;

        while (true) {
            int fetched = fetchPage(page, maxRetries);
            if (fetched < 0) {
                return;
            }
            totalFetched += fetched;
            if (fetched < PAGE_SIZE) {
                log.info("Card catalog sync complete. {} cards loaded.", totalFetched);
                return;
            }
            sleepUnchecked(200);
            page++;
        }
    }

    private int fetchPage(int page, int maxRetries) {
        String url = API_URL + "?q=" + SET_FILTER + "&page=" + page + "&pageSize=" + PAGE_SIZE;
        for (int attempt = 0; attempt < maxRetries; attempt++) {
            if (attempt > 0) {
                long backoff = (long) Math.pow(2, attempt) * 1000;
                log.warn("Retrying page {} (attempt {}/{}) after {}ms", page, attempt + 1, maxRetries, backoff);
                sleepUnchecked(backoff);
            }
            try {
                CardCatalogResponse response = restTemplate.getForObject(url, CardCatalogResponse.class);
                if (response == null || response.getData() == null || response.getData().isEmpty()) {
                    return -1;
                }

                List<CardEntity> entities = response.getData().stream()
                        .map(this::toEntity)
                        .filter(Objects::nonNull)
                        .toList();

                Set<String> existingIds = cardRepository.findAllById(
                        entities.stream().map(CardEntity::getId).toList()
                ).stream().map(CardEntity::getId).collect(Collectors.toSet());

                List<CardEntity> newEntities = entities.stream()
                        .filter(e -> !existingIds.contains(e.getId()))
                        .toList();

                if (!newEntities.isEmpty()) {
                    cardRepository.saveAll(newEntities);
                }

                Map<String, CardEntity> cacheMap = entities.stream()
                        .collect(Collectors.toMap(CardEntity::getId, Function.identity(), (a, b) -> b));
                cardCacheManager.putAll(cacheMap);

                return entities.size();
            } catch (Exception e) {
                log.warn("Failed to fetch page {} (attempt {}/{}): {}", page, attempt + 1, maxRetries, e.getMessage());
            }
        }
        log.error("Failed to sync page {} after {} retries.", page, maxRetries);
        return -1;
    }

    private static void sleepUnchecked(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private CardEntity toEntity(CardCatalogEntry entry) {
        if (entry.getSupertype() == null) {
            return null;
        }

        String normalized = Normalizer.normalize(entry.getSupertype(), Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toUpperCase();

        return switch (normalized) {
            case "POKEMON" -> toPokemonEntity(entry);
            case "TRAINER" -> toTrainerEntity(entry);
            case "ENERGY" -> toEnergyEntity(entry);
            default -> null;
        };
    }

    private PokemonCardEntity toPokemonEntity(CardCatalogEntry entry) {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId(entry.getId());
        entity.setName(entry.getName());
        entity.setRarity(entry.getRarity());

        entity.setHp(parseHp(entry.getHp()));
        entity.setTypes(entry.getTypes() != null
                ? entry.getTypes().stream().map(String::toUpperCase).toList()
                : List.of());
        entity.setStage(normalizeStage(entry.getSubtypes()));
        entity.setEvolvesFrom(entry.getEvolvesFrom());
        entity.setRetreatCost(entry.getRetreatCost() != null
                ? entry.getRetreatCost().stream().map(String::toUpperCase).toList()
                : List.of());
        entity.setConvertedRetreatCost(entry.getConvertedRetreatCost());

        entity.setWeaknesses(entry.getWeaknesses() != null
                ? entry.getWeaknesses().stream()
                    .map(w -> w.getType().toUpperCase() + ":" + w.getValue())
                    .toList()
                : List.of());
        entity.setResistances(entry.getResistances() != null
                ? entry.getResistances().stream()
                    .map(r -> r.getType().toUpperCase() + ":" + r.getValue())
                    .toList()
                : List.of());

        if (entry.getAttacks() != null) {
            List<AttackEntity> attacks = entry.getAttacks().stream()
                    .map(a -> {
                        Map<String, Integer> costMap = new HashMap<>();
                        if (a.getCost() != null) {
                            for (String c : a.getCost()) {
                                costMap.merge(c.toUpperCase(), 1, Integer::sum);
                            }
                        }
                        AttackEntity atk = new AttackEntity();
                        atk.setName(a.getName());
                        atk.setBaseDamage(parseDamage(a.getDamage()));
                        atk.setText(a.getText());
                        atk.setEnergyCost(costMap);
                        return atk;
                    })
                    .toList();
            entity.setAttacks(attacks);
        }

        return entity;
    }

    private TrainerCardEntity toTrainerEntity(CardCatalogEntry entry) {
        TrainerCardEntity entity = new TrainerCardEntity();
        entity.setId(entry.getId());
        entity.setName(entry.getName());
        entity.setRarity(entry.getRarity());

        entity.setText(entry.getFlavorText());
        if (entry.getSubtypes() != null && !entry.getSubtypes().isEmpty()) {
            try {
                entity.setEffectType(TrainerEffectType.valueOf(entry.getSubtypes().get(0).toUpperCase()));
            } catch (IllegalArgumentException e) {
                entity.setEffectType(TrainerEffectType.ITEM);
            }
        }

        return entity;
    }

    private EnergyCardEntity toEnergyEntity(CardCatalogEntry entry) {
        EnergyCardEntity entity = new EnergyCardEntity();
        entity.setId(entry.getId());
        entity.setName(entry.getName());
        entity.setRarity(entry.getRarity());

        if (entry.getTypes() != null && !entry.getTypes().isEmpty()) {
            try {
                entity.setEnergyType(EnergyType.valueOf(entry.getTypes().get(0).toUpperCase()));
            } catch (IllegalArgumentException e) {
                entity.setEnergyType(EnergyType.COLORLESS);
            }
        }

        return entity;
    }

    private int parseHp(String hp) {
        if (hp == null || hp.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(hp.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private int parseDamage(String damage) {
        if (damage == null || damage.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(damage.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String normalizeStage(List<String> subtypes) {
        if (subtypes == null) {
            return "BASIC";
        }
        for (String s : subtypes) {
            String upper = s.toUpperCase().replace(" ", "_");
            if (upper.contains("STAGE_2")) {
                return "STAGE_2";
            }
            if (upper.contains("STAGE_1")) {
                return "STAGE_1";
            }
            if (upper.contains("BASIC") || upper.contains("EX") || upper.contains("V-UNION")
                    || upper.contains("V_MAX") || upper.contains("VSTAR") || upper.contains("V")) {
                return "BASIC";
            }
        }
        return "BASIC";
    }
}
