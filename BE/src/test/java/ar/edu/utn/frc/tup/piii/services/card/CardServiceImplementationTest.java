package ar.edu.utn.frc.tup.piii.services.card;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.model.Attack;
import ar.edu.utn.frc.tup.piii.domains.model.EnergyCard;
import ar.edu.utn.frc.tup.piii.domains.model.PokemonCard;
import ar.edu.utn.frc.tup.piii.domains.model.TrainerCard;
import ar.edu.utn.frc.tup.piii.dtos.common.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.repositories.cache.CardCacheManager;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceImplementationTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private CardCacheManager cardCacheManager;

    @InjectMocks
    private CardServiceImplementation cardService;

    private CardDTO validPokemonCardDTO;
    private PokemonCardEntity pokemonCardEntity;
    private PokemonCard pokemonCard;

    @BeforeEach
    void setUp() {
        AttackDTO attackDTO = new AttackDTO();
        attackDTO.setName("Tackle");
        attackDTO.setBaseDamage(10);
        attackDTO.setText("A simple attack");
        attackDTO.setEnergyCost(Collections.singletonMap("Colorless", 1));

        validPokemonCardDTO = new CardDTO();
        validPokemonCardDTO.setId("base1-1");
        validPokemonCardDTO.setName("Bulbasaur");
        validPokemonCardDTO.setSupertype("POKEMON");
        validPokemonCardDTO.setRarity("Common");
        validPokemonCardDTO.setHp(60);
        validPokemonCardDTO.setTypes(List.of("Grass"));
        validPokemonCardDTO.setStage("Basic");
        validPokemonCardDTO.setAttacks(List.of(attackDTO));
        validPokemonCardDTO.setRetreatCost(1);

        pokemonCardEntity = new PokemonCardEntity();
        pokemonCardEntity.setId("base1-1");
        pokemonCardEntity.setName("Bulbasaur");
        pokemonCardEntity.setRarity("Common");
        pokemonCardEntity.setHp(60);
        pokemonCardEntity.setTypes(List.of("Grass"));
        pokemonCardEntity.setStage("Basic");
        pokemonCardEntity.setRetreatCost(List.of("Colorless"));
        pokemonCardEntity.setConvertedRetreatCost(1);

        pokemonCard = new PokemonCard();
        pokemonCard.setId("base1-1");
        pokemonCard.setName("Bulbasaur");
        pokemonCard.setRarity("Common");
        pokemonCard.setHp(60);
        pokemonCard.setTypes(List.of("Grass"));
        pokemonCard.setStage("Basic");
        pokemonCard.setRetreatCost(List.of("Colorless"));
        pokemonCard.setConvertedRetreatCost(1);
    }

    @Test
    void saveCard_withValidCard_returnsTrue() {
        when(cardRepository.findById("base1-1")).thenReturn(Optional.empty());
        when(modelMapper.map(validPokemonCardDTO, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, PokemonCardEntity.class)).thenReturn(pokemonCardEntity);

        boolean result = cardService.saveCard(validPokemonCardDTO);

        assertTrue(result);
        verify(cardRepository).save(pokemonCardEntity);
    }

    @Test
    void saveCard_withNullDTO_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> cardService.saveCard(null));
    }

    @Test
    void saveCard_withNullId_throwsIllegalArgumentException() {
        validPokemonCardDTO.setId(null);
        assertThrows(IllegalArgumentException.class, () -> cardService.saveCard(validPokemonCardDTO));
    }

    @Test
    void saveCard_withExistingId_throwsRuntimeException() {
        when(cardRepository.findById("base1-1")).thenReturn(Optional.of(pokemonCardEntity));

        assertThrows(RuntimeException.class, () -> cardService.saveCard(validPokemonCardDTO));
    }

    @Test
    void getCardById_cacheHit_returnsCardDTO() {
        CardDTO expectedDTO = new CardDTO();
        expectedDTO.setId("base1-1");
        expectedDTO.setName("Bulbasaur");

        when(cardCacheManager.getCard("base1-1")).thenReturn(pokemonCardEntity);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(expectedDTO);
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);

        Optional<CardDTO> result = cardService.getCardById("base1-1");

        assertTrue(result.isPresent());
        assertEquals("base1-1", result.get().getId());
        verify(cardCacheManager).getCard("base1-1");
        verify(cardRepository, never()).findById(anyString());
    }

    @Test
    void getCardById_cacheMiss_dbHit_returnsCardDTO() {
        CardDTO expectedDTO = new CardDTO();
        expectedDTO.setId("base1-1");
        expectedDTO.setName("Bulbasaur");

        when(cardCacheManager.getCard("base1-1")).thenReturn(null);
        when(cardRepository.findById("base1-1")).thenReturn(Optional.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(expectedDTO);

        Optional<CardDTO> result = cardService.getCardById("base1-1");

        assertTrue(result.isPresent());
        verify(cardCacheManager).putCard(eq("base1-1"), eq(pokemonCardEntity));
    }

    @Test
    void getCardById_notFound_returnsEmpty() {
        when(cardCacheManager.getCard("nonexistent")).thenReturn(null);
        when(cardRepository.findById("nonexistent")).thenReturn(Optional.empty());

        Optional<CardDTO> result = cardService.getCardById("nonexistent");

        assertTrue(result.isEmpty());
    }

    @Test
    void getCardBySuperType_returnsPaginatedResults() {
        Page<CardEntity> page = new PageImpl<>(List.of(pokemonCardEntity));
        when(cardRepository.findBySupertype("POKEMON", PageRequest.of(0, 20))).thenReturn(page);
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        Page<CardDTO> result = cardService.getCardBySuperType("POKEMON", PageRequest.of(0, 20));

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void getAll_withCards_returnsList() {
        when(cardRepository.findAll()).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.getAll();

        assertEquals(1, result.size());
    }

    @Test
    void getAll_emptyDatabase_returnsEmptyList() {
        when(cardRepository.findAll()).thenReturn(Collections.emptyList());

        List<CardDTO> result = cardService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getCardPaginated_returnsPage() {
        Page<CardEntity> page = new PageImpl<>(List.of(pokemonCardEntity));
        when(cardRepository.findAll(PageRequest.of(0, 20))).thenReturn(page);
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        Page<CardDTO> result = cardService.getCardPaginated(PageRequest.of(0, 20));

        assertEquals(1, result.getTotalElements());
    }

    @Test
    void getCacheSize_returnsSize() {
        when(cardCacheManager.estimatedSize()).thenReturn(100L);

        long result = cardService.getCacheSize();

        assertEquals(100L, result);
    }

    @Test
    void searchCards_withNoFilters_returnsAllCards() {
        when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.searchCards(null, null, null, null);

        assertEquals(1, result.size());
    }

    @Test
    void searchCards_withNameFilter_callsRepositoryWithSpec() {
        when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.searchCards(null, null, null, "Bulbasaur");

        assertEquals(1, result.size());
        verify(cardRepository).findAll(any(Specification.class));
    }

    @Test
    void searchCards_withRarityFilter_callsRepositoryWithSpec() {
        when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.searchCards(null, null, "Common", null);

        assertEquals(1, result.size());
        verify(cardRepository).findAll(any(Specification.class));
    }

    @Test
    void searchCards_withPokemonTypeFilter_callsRepositoryWithSpec() {
        when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.searchCards("Grass", null, null, null);

        assertEquals(1, result.size());
        verify(cardRepository).findAll(any(Specification.class));
    }

    @Test
    void searchCards_withEffectTypeFilter_callsRepositoryWithSpec() {
        when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(pokemonCardEntity));
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        List<CardDTO> result = cardService.searchCards(null, "ITEM", null, null);

        assertEquals(1, result.size());
        verify(cardRepository).findAll(any(Specification.class));
    }

    // ======================================================================
    // saveCard — additional supertype branches
    // ======================================================================

    @Test
    void saveCard_withEnergySupertype_returnsTrue() {
        // Arrange
        CardDTO energyDTO = new CardDTO();
        energyDTO.setId("en-001");
        energyDTO.setSupertype("ENERGY");

        EnergyCard energyDomain = new EnergyCard();
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");

        when(cardRepository.findById("en-001")).thenReturn(Optional.empty());
        when(modelMapper.map(energyDTO, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(energyDomain, EnergyCardEntity.class)).thenReturn(energyEntity);

        // Act
        boolean result = cardService.saveCard(energyDTO);

        // Assert
        assertTrue(result);
        verify(cardRepository).save(energyEntity);
    }

    @Test
    void saveCard_withTrainerSupertype_returnsTrue() {
        // Arrange
        CardDTO trainerDTO = new CardDTO();
        trainerDTO.setId("tr-001");
        trainerDTO.setSupertype("TRAINER");

        TrainerCard trainerDomain = new TrainerCard();
        TrainerCardEntity trainerEntity = new TrainerCardEntity();
        trainerEntity.setId("tr-001");

        when(cardRepository.findById("tr-001")).thenReturn(Optional.empty());
        when(modelMapper.map(trainerDTO, TrainerCard.class)).thenReturn(trainerDomain);
        when(modelMapper.map(trainerDomain, TrainerCardEntity.class)).thenReturn(trainerEntity);

        // Act
        boolean result = cardService.saveCard(trainerDTO);

        // Assert
        assertTrue(result);
        verify(cardRepository).save(trainerEntity);
    }

    @Test
    void saveCard_withNullSupertype_throwsRuntimeException() {
        // Arrange
        CardDTO dto = new CardDTO();
        dto.setId("card-001");
        dto.setSupertype(null);

        when(cardRepository.findById("card-001")).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> cardService.saveCard(dto));
    }

    @Test
    void saveCard_withUnknownSupertype_throwsRuntimeExceptionWithMessage() {
        // Arrange
        CardDTO dto = new CardDTO();
        dto.setId("card-001");
        dto.setSupertype("MEGA");

        when(cardRepository.findById("card-001")).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException ex = assertThrows(RuntimeException.class, () -> cardService.saveCard(dto));
        assertTrue(ex.getMessage().contains("Unknown supertype"));
    }

    // ======================================================================
    // getCardById — entity-type branches (EnergyCardEntity, TrainerCardEntity, unknown)
    // ======================================================================

    @Test
    void getCardById_withEnergyCardEntityInCache_returnsDTO() {
        // Arrange
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");
        EnergyCard energyDomain = new EnergyCard();
        CardDTO expectedDTO = new CardDTO();
        expectedDTO.setId("en-001");
        expectedDTO.setSupertype("ENERGY");

        when(cardCacheManager.getCard("en-001")).thenReturn(energyEntity);
        when(modelMapper.map(energyEntity, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(energyDomain, CardDTO.class)).thenReturn(expectedDTO);

        // Act
        Optional<CardDTO> result = cardService.getCardById("en-001");

        // Assert
        assertTrue(result.isPresent());
        assertEquals("ENERGY", result.get().getSupertype());
    }

    @Test
    void getCardById_withTrainerCardEntityInCache_returnsDTO() {
        // Arrange
        TrainerCardEntity trainerEntity = new TrainerCardEntity();
        trainerEntity.setId("tr-001");
        TrainerCard trainerDomain = new TrainerCard();
        CardDTO expectedDTO = new CardDTO();
        expectedDTO.setId("tr-001");
        expectedDTO.setSupertype("TRAINER");

        when(cardCacheManager.getCard("tr-001")).thenReturn(trainerEntity);
        when(modelMapper.map(trainerEntity, TrainerCard.class)).thenReturn(trainerDomain);
        when(modelMapper.map(trainerDomain, CardDTO.class)).thenReturn(expectedDTO);

        // Act
        Optional<CardDTO> result = cardService.getCardById("tr-001");

        // Assert
        assertTrue(result.isPresent());
        assertEquals("TRAINER", result.get().getSupertype());
    }

    @Test
    void getCardById_withUnknownEntityType_throwsRuntimeException() {
        // Arrange — a Mockito mock of the abstract class is NOT an instance of any known subtype
        CardEntity unknownEntity = mock(CardEntity.class);
        when(cardCacheManager.getCard("unknown-1")).thenReturn(unknownEntity);

        // Act & Assert
        assertThrows(RuntimeException.class, () -> cardService.getCardById("unknown-1"));
    }

    // ======================================================================
    // isBasicEnergy — all branches
    // ======================================================================

    @Test
    void isBasicEnergy_should_returnFalse_when_cardNotFound() {
        when(cardCacheManager.getCard("missing")).thenReturn(null);
        when(cardRepository.findById("missing")).thenReturn(Optional.empty());

        assertFalse(cardService.isBasicEnergy("missing"));
    }

    @Test
    void isBasicEnergy_should_returnFalse_when_supertypeIsNotEnergy() {
        // Reuse the pokemon card fixtures from @BeforeEach
        CardDTO pokemonDTO = new CardDTO();
        pokemonDTO.setId("base1-1");
        pokemonDTO.setSupertype("POKEMON");

        when(cardCacheManager.getCard("base1-1")).thenReturn(pokemonCardEntity);
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(pokemonDTO);

        assertFalse(cardService.isBasicEnergy("base1-1"));
    }

    @Test
    void isBasicEnergy_should_returnFalse_when_energyTypeIsNull() {
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");
        EnergyCard energyDomain = new EnergyCard();
        CardDTO energyDTO = new CardDTO();
        energyDTO.setId("en-001");
        energyDTO.setSupertype("ENERGY");
        energyDTO.setEnergyType(null);

        when(cardCacheManager.getCard("en-001")).thenReturn(energyEntity);
        when(modelMapper.map(energyEntity, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(energyDomain, CardDTO.class)).thenReturn(energyDTO);

        assertFalse(cardService.isBasicEnergy("en-001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"WATER", "FIRE", "GRASS", "LIGHTNING", "ELECTRIC",
                            "PSYCHIC", "FIGHTING", "METAL", "DARK", "FAIRY"})
    void isBasicEnergy_should_returnTrue_when_basicEnergyType(String energyType) {
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");
        EnergyCard energyDomain = new EnergyCard();
        CardDTO energyDTO = new CardDTO();
        energyDTO.setId("en-001");
        energyDTO.setSupertype("ENERGY");
        energyDTO.setEnergyType(energyType);

        when(cardCacheManager.getCard("en-001")).thenReturn(energyEntity);
        when(modelMapper.map(energyEntity, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(energyDomain, CardDTO.class)).thenReturn(energyDTO);

        assertTrue(cardService.isBasicEnergy("en-001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"COLORLESS", "DRAGON", "UNKNOWN_TYPE"})
    void isBasicEnergy_should_returnFalse_when_nonBasicEnergyType(String energyType) {
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");
        EnergyCard energyDomain = new EnergyCard();
        CardDTO energyDTO = new CardDTO();
        energyDTO.setId("en-001");
        energyDTO.setSupertype("ENERGY");
        energyDTO.setEnergyType(energyType);

        when(cardCacheManager.getCard("en-001")).thenReturn(energyEntity);
        when(modelMapper.map(energyEntity, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(energyDomain, CardDTO.class)).thenReturn(energyDTO);

        assertFalse(cardService.isBasicEnergy("en-001"));
    }

    // ======================================================================
    // getCardBySuperType — trim + toUpperCase
    // ======================================================================

    @Test
    void getCardBySuperType_withLeadingTrailingSpacesAndLowerCase_trimsAndUppercases() {
        Page<CardEntity> page = new PageImpl<>(List.of(pokemonCardEntity));
        when(cardRepository.findBySupertype("POKEMON", PageRequest.of(0, 10))).thenReturn(page);
        when(modelMapper.map(pokemonCardEntity, PokemonCard.class)).thenReturn(pokemonCard);
        when(modelMapper.map(pokemonCard, CardDTO.class)).thenReturn(new CardDTO());

        Page<CardDTO> result = cardService.getCardBySuperType("  pokemon  ", PageRequest.of(0, 10));

        assertEquals(1, result.getTotalElements());
        verify(cardRepository).findBySupertype("POKEMON", PageRequest.of(0, 10));
    }

    // ======================================================================
    // getAll — mixed entity types
    // ======================================================================

    @Test
    void getAll_withEnergyAndTrainerCards_mapsAllEntityTypes() {
        EnergyCardEntity energyEntity = new EnergyCardEntity();
        energyEntity.setId("en-001");
        TrainerCardEntity trainerEntity = new TrainerCardEntity();
        trainerEntity.setId("tr-001");

        EnergyCard energyDomain = new EnergyCard();
        TrainerCard trainerDomain = new TrainerCard();
        CardDTO energyDTO = new CardDTO();
        CardDTO trainerDTO = new CardDTO();

        when(cardRepository.findAll()).thenReturn(List.of(energyEntity, trainerEntity));
        when(modelMapper.map(energyEntity, EnergyCard.class)).thenReturn(energyDomain);
        when(modelMapper.map(trainerEntity, TrainerCard.class)).thenReturn(trainerDomain);
        when(modelMapper.map(energyDomain, CardDTO.class)).thenReturn(energyDTO);
        when(modelMapper.map(trainerDomain, CardDTO.class)).thenReturn(trainerDTO);

        List<CardDTO> result = cardService.getAll();

        assertEquals(2, result.size());
    }
}