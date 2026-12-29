package ar.edu.utn.frc.tup.piii.services.card;

import ar.edu.utn.frc.tup.piii.domains.entities.*;
import ar.edu.utn.frc.tup.piii.domains.model.*;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.repositories.cache.CardCacheManager;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.util.List;
import java.util.Optional;

@AllArgsConstructor
@Service
public class CardServiceImplementation implements CardService {

    private final CardRepository cardRepository;
    private final ModelMapper modelMapper;
    private final CardCacheManager cardCacheManager;

    @Override
    public boolean saveCard(CardDTO cardDTO) {
        if (cardDTO == null || cardDTO.getId() == null) {
            throw new IllegalArgumentException("Card ID is required");
        }

        if (cardRepository.findById(cardDTO.getId()).isPresent()) {
            throw new RuntimeException("Card already exists with id: " + cardDTO.getId());
        }

        Card cardDomain = mapDTOToCard(cardDTO);
        CardEntity cardEntity = mapToCardEntity(cardDomain);

        cardRepository.save(cardEntity);
        return true;
    }

    @Override
    public Optional<CardDTO> getCardById(String id) {
        CardEntity entity = cardCacheManager.getCard(id);

        if (entity == null) {
            Optional<CardEntity> dbEntity = cardRepository.findById(id);
            if (dbEntity.isPresent()) {
                entity = dbEntity.get();
                cardCacheManager.putCard(id, entity);
            } else {
                return Optional.empty();
            }
        }

        // Convertimos Entity -> Dominio -> DTO
        Card domain = mapToCard(entity);
        return Optional.of(modelMapper.map(domain, CardDTO.class));
    }

    @Override
    public Page<CardDTO> getCardBySuperType(String superType, Pageable pageable) {
        return cardRepository.findBySupertype(superType.trim().toUpperCase(), pageable)
                .map(this::mapToCard)
                .map(card -> modelMapper.map(card, CardDTO.class));
    }

    @Override
    public List<CardDTO> getAll() {
        List<CardEntity> entities = cardRepository.findAll();
        return entities.stream()
                .map(this::mapToCard)
                .map(card -> modelMapper.map(card, CardDTO.class))
                .toList();
    }

    @Override
    public Page<CardDTO> getCardPaginated(Pageable pageable) {
        return cardRepository.findAll(pageable)
                .map(this::mapToCard)
                .map(card -> modelMapper.map(card, CardDTO.class));
    }

    private static final java.util.Set<String> BASIC_ENERGY_TYPES_SET = java.util.Set.of(
            "WATER", "FIRE", "GRASS", "LIGHTNING", "ELECTRIC",
            "PSYCHIC", "FIGHTING", "METAL", "DARK", "DARKNESS", "FAIRY");

    private static final java.util.List<String> BASIC_ENERGY_KEYWORDS = java.util.List.of(
            "fire", "water", "grass", "lightning", "electric",
            "psychic", "fighting", "metal", "darkness", "dark", "fairy");

    @Override
    public boolean isBasicEnergy(String cardId) {
        Optional<CardDTO> cardOpt = getCardById(cardId);
        if (cardOpt.isEmpty()) {
            return false;
        }
        CardDTO card = cardOpt.get();
        if (!"ENERGY".equalsIgnoreCase(card.getSupertype())) {
            return false;
        }
        String energyType = card.getEnergyType();
        if (energyType != null && !energyType.isBlank()) {
            if (BASIC_ENERGY_TYPES_SET.contains(energyType.toUpperCase())) {
                return true;
            }
        }
        // Fallback: name-based detection for cards whose energyType wasn't stored correctly
        if (card.getName() != null) {
            String nameLower = card.getName().toLowerCase();
            return BASIC_ENERGY_KEYWORDS.stream().anyMatch(nameLower::contains);
        }
        return false;
    }

    @Override
    public long getCacheSize() {
        return cardCacheManager.estimatedSize();
    }

    @Override
    public List<CardDTO> searchCards(String pokemonType, String effectType, String rarity, String name) {
        Specification<CardEntity> spec = buildSearchSpecification(pokemonType, effectType, rarity, name);
        List<CardEntity> entities = cardRepository.findAll(spec);

        return entities.stream()
                .map(this::mapToCard)
                .map(card -> modelMapper.map(card, CardDTO.class))
                .toList();
    }

    private Specification<CardEntity> buildSearchSpecification(String pokemonType, String effectType, String rarity, String name) {
        return (root, query, criteriaBuilder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();

            if (name != null && !name.isBlank()) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")),
                        "%" + name.toLowerCase() + "%"));
            }

            if (rarity != null && !rarity.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("rarity")),
                        rarity.toLowerCase()));
            }

            if (pokemonType != null && !pokemonType.isBlank()) {
                Join<CardEntity, String> typesJoin = root.join("types", JoinType.INNER);
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(typesJoin),
                        pokemonType.toLowerCase()));
            }

            if (effectType != null && !effectType.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("effectType")),
                        effectType.toUpperCase()));
            }

            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    // Métodos de mapeo
    private Card mapToCard(CardEntity entity) {
        if (entity instanceof PokemonCardEntity) {
            return modelMapper.map(entity, PokemonCard.class);
        } else if (entity instanceof EnergyCardEntity) {
            return modelMapper.map(entity, EnergyCard.class);
        } else if (entity instanceof TrainerCardEntity) {
            return modelMapper.map(entity, TrainerCard.class);
        }
        throw new RuntimeException("Unknown entity type: " + entity.getClass());
    }

    private CardEntity mapToCardEntity(Card card) {
        if (card instanceof PokemonCard) {
            return modelMapper.map(card, PokemonCardEntity.class);
        } else if (card instanceof EnergyCard) {
            return modelMapper.map(card, EnergyCardEntity.class);
        } else if (card instanceof TrainerCard) {
            return modelMapper.map(card, TrainerCardEntity.class);
        }
        throw new RuntimeException("Unknown card type: " + card.getClass());
    }

    private Card mapDTOToCard(CardDTO dto) {
        if (dto.getSupertype() == null) {
            throw new RuntimeException("Supertype cannot be null");
        }
        return switch (dto.getSupertype().toUpperCase()) {
            case "POKEMON" -> modelMapper.map(dto, PokemonCard.class);
            case "ENERGY"  -> modelMapper.map(dto, EnergyCard.class);
            case "TRAINER" -> modelMapper.map(dto, TrainerCard.class);
            default -> throw new RuntimeException("Unknown supertype: " + dto.getSupertype());
        };
    }
}