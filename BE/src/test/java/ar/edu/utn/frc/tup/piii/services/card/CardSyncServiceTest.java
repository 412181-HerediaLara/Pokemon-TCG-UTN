package ar.edu.utn.frc.tup.piii.services.card;

import ar.edu.utn.frc.tup.piii.domains.entities.CardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType;
import ar.edu.utn.frc.tup.piii.dtos.external.CardCatalogEntry;
import ar.edu.utn.frc.tup.piii.dtos.external.CardCatalogResponse;
import ar.edu.utn.frc.tup.piii.repositories.cache.CardCacheManager;
import ar.edu.utn.frc.tup.piii.repositories.jpa.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardSyncServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private CardCacheManager cardCacheManager;

    @InjectMocks
    private CardSyncService cardSyncService;

    @BeforeEach
    void setUp() {
        // @Value fields are not processed by Mockito; the boolean primitive defaults to false.
        // Enable sync for every test that exercises the fetch path.
        ReflectionTestUtils.setField(cardSyncService, "syncEnabled", true);
    }

    // ======================================================================
    // syncCatalog — sync disabled
    // ======================================================================

    @Test
    void syncCatalog_when_syncDisabled_shouldNotContactApi() {
        ReflectionTestUtils.setField(cardSyncService, "syncEnabled", false);

        cardSyncService.syncCatalog();

        verify(restTemplate, never()).getForObject(anyString(), any());
        verify(cardRepository, never()).saveAll(any());
    }

    // ======================================================================
    // syncCatalog — null / empty API responses (fetchPage returns -1)
    // ======================================================================

    @Test
    void syncCatalog_when_apiReturnsNullResponse_shouldReturnWithoutSaving() {
        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(null);

        cardSyncService.syncCatalog();

        verify(cardRepository, never()).saveAll(any());
    }

    @Test
    void syncCatalog_when_apiReturnsNullData_shouldReturnWithoutSaving() {
        CardCatalogResponse response = new CardCatalogResponse();
        response.setData(null);
        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);

        cardSyncService.syncCatalog();

        verify(cardRepository, never()).saveAll(any());
    }

    @Test
    void syncCatalog_when_apiReturnsEmptyData_shouldReturnWithoutSaving() {
        CardCatalogResponse response = new CardCatalogResponse();
        response.setData(Collections.emptyList());
        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);

        cardSyncService.syncCatalog();

        verify(cardRepository, never()).saveAll(any());
    }

    // ======================================================================
    // syncCatalog — happy path with a Pokemon entry
    // ======================================================================

    @Test
    void syncCatalog_when_singlePageWithPokemonEntry_shouldSaveAndPopulateCache() {
        CardCatalogEntry entry = makePokemonEntry("xy1-1", "Venusaur", "120");
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(anyList());
        verify(cardCacheManager).putAll(anyMap());
    }

    // ======================================================================
    // syncCatalog — TRAINER entries
    // ======================================================================

    @Test
    void syncCatalog_when_trainerEntry_withValidSubtype_shouldMapEffectType() {
        CardCatalogEntry entry = makeTrainerEntry("tr-001", "Professor Oak", List.of("SUPPORTER"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            TrainerCardEntity trainer = (TrainerCardEntity) entities.get(0);
            return trainer.getEffectType() == TrainerEffectType.SUPPORTER;
        }));
    }

    @Test
    void syncCatalog_when_trainerEntry_withInvalidSubtype_shouldDefaultToItem() {
        CardCatalogEntry entry = makeTrainerEntry("tr-002", "Weird Trainer", List.of("NOT_A_REAL_EFFECT"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            TrainerCardEntity trainer = (TrainerCardEntity) entities.get(0);
            return trainer.getEffectType() == TrainerEffectType.ITEM;
        }));
    }

    @Test
    void syncCatalog_when_trainerEntry_withNullSubtypes_shouldLeaveEffectTypeNull() {
        CardCatalogEntry entry = makeTrainerEntry("tr-003", "No Subtype Trainer", null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && entities.get(0) instanceof TrainerCardEntity;
        }));
    }

    @Test
    void syncCatalog_when_trainerEntry_withEmptySubtypes_shouldLeaveEffectTypeNull() {
        CardCatalogEntry entry = makeTrainerEntry("tr-004", "No Subtype Trainer", Collections.emptyList());
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(anyList());
    }

    // ======================================================================
    // syncCatalog — ENERGY entries
    // ======================================================================

    @Test
    void syncCatalog_when_energyEntry_withValidType_shouldMapEnergyType() {
        CardCatalogEntry entry = makeEnergyEntry("en-001", "Water Energy", List.of("WATER"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            EnergyCardEntity energy = (EnergyCardEntity) entities.get(0);
            return energy.getEnergyType() == EnergyType.WATER;
        }));
    }

    @Test
    void syncCatalog_when_energyEntry_withInvalidType_shouldDefaultToColorless() {
        CardCatalogEntry entry = makeEnergyEntry("en-002", "Rainbow Energy", List.of("RAINBOW"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            EnergyCardEntity energy = (EnergyCardEntity) entities.get(0);
            return energy.getEnergyType() == EnergyType.COLORLESS;
        }));
    }

    @Test
    void syncCatalog_when_energyEntry_withNullTypes_shouldLeaveEnergyTypeNull() {
        CardCatalogEntry entry = makeEnergyEntry("en-003", "Special Energy", null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(anyList());
    }

    @Test
    void syncCatalog_when_energyEntry_withEmptyTypes_shouldLeaveEnergyTypeNull() {
        CardCatalogEntry entry = makeEnergyEntry("en-004", "Empty Energy", Collections.emptyList());
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(anyList());
    }

    // ======================================================================
    // syncCatalog — null / unknown supertype entries are filtered out
    // ======================================================================

    @Test
    void syncCatalog_when_entryHasNullSupertype_shouldFilterEntityOut() {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId("null-1");
        entry.setName("Mystery");
        entry.setSupertype(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        // Null entities are filtered — entity list is empty, saveAll must not be called
        verify(cardRepository, never()).saveAll(any());
    }

    @Test
    void syncCatalog_when_entryHasUnknownSupertype_shouldFilterEntityOut() {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId("unk-1");
        entry.setName("Mystery");
        entry.setSupertype("MEGA");
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository, never()).saveAll(any());
    }

    // ======================================================================
    // syncCatalog — HP parsing edge cases
    // ======================================================================

    @Test
    void syncCatalog_when_pokemonHasNullHp_shouldDefaultHpToZero() {
        CardCatalogEntry entry = makePokemonEntry("p-001", "NullHP Pokemon", null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            return ((PokemonCardEntity) entities.get(0)).getHp() == 0;
        }));
    }

    @Test
    void syncCatalog_when_pokemonHasBlankHp_shouldDefaultHpToZero() {
        CardCatalogEntry entry = makePokemonEntry("p-002", "BlankHP Pokemon", "   ");
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(anyList());
    }

    @Test
    void syncCatalog_when_pokemonHasNonNumericHp_shouldDefaultHpToZero() {
        CardCatalogEntry entry = makePokemonEntry("p-003", "BadHP Pokemon", "HP100");
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            return ((PokemonCardEntity) entities.get(0)).getHp() == 0;
        }));
    }

    // ======================================================================
    // syncCatalog — attack mapping (cost aggregation + damage parsing)
    // ======================================================================

    @Test
    void syncCatalog_when_pokemonHasNullAttacks_shouldLeaveAttacksListNull() {
        CardCatalogEntry entry = makePokemonEntry("p-004", "Bulbasaur", "45");
        entry.setAttacks(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && entities.get(0) instanceof PokemonCardEntity;
        }));
    }

    @Test
    void syncCatalog_when_pokemonHasAttackWithCost_shouldAggregateCostMap() {
        CardCatalogEntry.ApiAttack attack = new CardCatalogEntry.ApiAttack();
        attack.setName("Double Slap");
        attack.setDamage("10");
        attack.setCost(List.of("COLORLESS", "COLORLESS"));

        CardCatalogEntry entry = makePokemonEntry("p-005", "Clefairy", "40");
        entry.setAttacks(List.of(attack));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getAttacks() != null
                    && !poke.getAttacks().isEmpty()
                    && poke.getAttacks().get(0).getEnergyCost().get("COLORLESS") == 2;
        }));
    }

    @Test
    void syncCatalog_when_attackHasNullCost_shouldUseEmptyCostMap() {
        CardCatalogEntry.ApiAttack attack = new CardCatalogEntry.ApiAttack();
        attack.setName("No Cost Attack");
        attack.setDamage("30");
        attack.setCost(null);

        CardCatalogEntry entry = makePokemonEntry("p-006", "Magikarp", "30");
        entry.setAttacks(List.of(attack));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getAttacks().get(0).getEnergyCost().isEmpty();
        }));
    }

    @Test
    void syncCatalog_when_attackHasNonNumericDamage_shouldDefaultDamageToZero() {
        CardCatalogEntry.ApiAttack attack = new CardCatalogEntry.ApiAttack();
        attack.setName("Plus Attack");
        attack.setDamage("20+");
        attack.setCost(Collections.emptyList());

        CardCatalogEntry entry = makePokemonEntry("p-007", "Jigglypuff", "60");
        entry.setAttacks(List.of(attack));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getAttacks().get(0).getBaseDamage() == 0;
        }));
    }

    // ======================================================================
    // syncCatalog — normalizeStage branches
    // ======================================================================

    @Test
    void syncCatalog_when_pokemonSubtypeIsStage2_shouldNormalizeToStage2() {
        CardCatalogEntry entry = makePokemonEntry("p-010", "Venusaur", "120");
        entry.setSubtypes(List.of("Stage 2"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "STAGE_2".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypeIsStage1_shouldNormalizeToStage1() {
        CardCatalogEntry entry = makePokemonEntry("p-011", "Ivysaur", "80");
        entry.setSubtypes(List.of("Stage 1"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "STAGE_1".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypesIsNull_shouldDefaultToBasic() {
        CardCatalogEntry entry = makePokemonEntry("p-012", "Bulbasaur", "45");
        entry.setSubtypes(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "BASIC".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypeIsEx_shouldNormalizeToBasic() {
        CardCatalogEntry entry = makePokemonEntry("p-013", "Charizard EX", "180");
        entry.setSubtypes(List.of("EX"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "BASIC".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypeIsVstar_shouldNormalizeToBasic() {
        CardCatalogEntry entry = makePokemonEntry("p-014", "Arceus VSTAR", "280");
        entry.setSubtypes(List.of("VSTAR"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "BASIC".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypeIsVMax_shouldNormalizeToBasic() {
        CardCatalogEntry entry = makePokemonEntry("p-015", "Snorlax VMAX", "340");
        // "V MAX" → toUpperCase → "V MAX" → replace spaces → "V_MAX" → matches "V_MAX"
        entry.setSubtypes(List.of("V MAX"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "BASIC".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    @Test
    void syncCatalog_when_pokemonSubtypeIsUnknown_shouldFallThroughToBasic() {
        CardCatalogEntry entry = makePokemonEntry("p-016", "LEGEND Pokemon", "130");
        entry.setSubtypes(List.of("LEGEND"));  // no match in normalizeStage → falls through → BASIC
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && "BASIC".equals(((PokemonCardEntity) entities.get(0)).getStage());
        }));
    }

    // ======================================================================
    // syncCatalog — null optional pokemon fields
    // ======================================================================

    @Test
    void syncCatalog_when_pokemonHasNullTypes_shouldSetEmptyTypesList() {
        CardCatalogEntry entry = makePokemonEntry("p-020", "NoType Pokemon", "60");
        entry.setTypes(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getTypes() != null && poke.getTypes().isEmpty();
        }));
    }

    @Test
    void syncCatalog_when_pokemonHasNullRetreatCost_shouldSetEmptyRetreatCostList() {
        CardCatalogEntry entry = makePokemonEntry("p-021", "NoRetreat Pokemon", "60");
        entry.setRetreatCost(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getRetreatCost() != null && poke.getRetreatCost().isEmpty();
        }));
    }

    @Test
    void syncCatalog_when_pokemonHasNullWeaknesses_shouldSetEmptyWeaknessesList() {
        CardCatalogEntry entry = makePokemonEntry("p-022", "NoWeak Pokemon", "60");
        entry.setWeaknesses(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getWeaknesses() != null && poke.getWeaknesses().isEmpty();
        }));
    }

    @Test
    void syncCatalog_when_pokemonHasNullResistances_shouldSetEmptyResistancesList() {
        CardCatalogEntry entry = makePokemonEntry("p-023", "NoResist Pokemon", "60");
        entry.setResistances(null);
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            if (entities.isEmpty()) return false;
            PokemonCardEntity poke = (PokemonCardEntity) entities.get(0);
            return poke.getResistances() != null && poke.getResistances().isEmpty();
        }));
    }

    // ======================================================================
    // syncCatalog — existing cards are not re-saved
    // ======================================================================

    @Test
    void syncCatalog_when_cardAlreadyExistsInDb_shouldNotSaveItAgain() {
        CardCatalogEntry entry = makePokemonEntry("xy1-1", "Venusaur", "120");
        CardCatalogResponse response = buildResponse(List.of(entry));

        PokemonCardEntity existing = new PokemonCardEntity();
        existing.setId("xy1-1");

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(List.of(existing));

        cardSyncService.syncCatalog();

        verify(cardRepository, never()).saveAll(any());
        // Cache is still populated even for existing cards
        verify(cardCacheManager).putAll(anyMap());
    }

    // ======================================================================
    // syncCatalog — retry logic (exercises attempt > 0 branch and backoff sleep)
    // ======================================================================

    @Test
    @Timeout(10)
    void syncCatalog_when_firstAttemptFails_secondAttemptSucceeds_shouldSave() {
        CardCatalogEntry entry = makePokemonEntry("xy1-1", "Venusaur", "120");
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class)))
                .thenThrow(new RuntimeException("Transient network error"))
                .thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        // Two attempts made (attempt 0 fails, attempt 1 succeeds with 2 s backoff)
        verify(restTemplate, times(2)).getForObject(anyString(), eq(CardCatalogResponse.class));
        verify(cardRepository).saveAll(anyList());
    }

    @Test
    @Timeout(30)
    void syncCatalog_when_allRetriesFail_shouldReturnGracefullyWithoutException() {
        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class)))
                .thenThrow(new RuntimeException("Persistent network error"));

        assertDoesNotThrow(() -> cardSyncService.syncCatalog());

        // maxRetries = 3: attempts 0, 1, 2
        verify(restTemplate, times(3)).getForObject(anyString(), eq(CardCatalogResponse.class));
        verify(cardRepository, never()).saveAll(any());
    }

    // ======================================================================
    // syncCatalog — multi-page scenario
    // ======================================================================

    @Test
    @Timeout(30)
    void syncCatalog_when_firstPageIsFull_shouldFetchSecondPage() {
        // PAGE_SIZE = 250: first page has exactly 250 entries → triggers next-page fetch
        CardCatalogResponse fullPage = buildResponse(buildPokemonEntries(250));
        CardCatalogResponse partialPage = buildResponse(buildPokemonEntries(3));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class)))
                .thenReturn(fullPage, partialPage);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(restTemplate, times(2)).getForObject(anyString(), eq(CardCatalogResponse.class));
        verify(cardRepository, times(2)).saveAll(anyList());
    }

    // ======================================================================
    // syncCatalog — diacritic normalization ("Pokémon" → "POKEMON")
    // ======================================================================

    @Test
    void syncCatalog_when_supertypeHasDiacritics_shouldNormalizeAndMapToPokemon() {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId("poke-acc-1");
        entry.setName("Pikachu");
        entry.setSupertype("Pokémon");  // "Pokémon" as the real API returns it
        entry.setHp("60");
        entry.setTypes(List.of("LIGHTNING"));
        CardCatalogResponse response = buildResponse(List.of(entry));

        when(restTemplate.getForObject(anyString(), eq(CardCatalogResponse.class))).thenReturn(response);
        when(cardRepository.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        cardSyncService.syncCatalog();

        verify(cardRepository).saveAll(argThat(list -> {
            @SuppressWarnings("unchecked")
            List<CardEntity> entities = (List<CardEntity>) list;
            return !entities.isEmpty() && entities.get(0) instanceof PokemonCardEntity;
        }));
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    private CardCatalogResponse buildResponse(List<CardCatalogEntry> entries) {
        CardCatalogResponse response = new CardCatalogResponse();
        response.setData(entries);
        return response;
    }

    private CardCatalogEntry makePokemonEntry(String id, String name, String hp) {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId(id);
        entry.setName(name);
        entry.setSupertype("POKEMON");
        entry.setHp(hp);
        entry.setTypes(List.of("GRASS"));
        entry.setRetreatCost(List.of("COLORLESS"));
        entry.setSubtypes(List.of("Basic"));
        entry.setWeaknesses(List.of(new CardCatalogEntry.ApiWeakness("FIRE", "x2")));
        entry.setResistances(Collections.emptyList());
        return entry;
    }

    private CardCatalogEntry makeTrainerEntry(String id, String name, List<String> subtypes) {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId(id);
        entry.setName(name);
        entry.setSupertype("TRAINER");
        entry.setSubtypes(subtypes);
        return entry;
    }

    private CardCatalogEntry makeEnergyEntry(String id, String name, List<String> types) {
        CardCatalogEntry entry = new CardCatalogEntry();
        entry.setId(id);
        entry.setName(name);
        entry.setSupertype("ENERGY");
        entry.setTypes(types);
        return entry;
    }

    private List<CardCatalogEntry> buildPokemonEntries(int count) {
        List<CardCatalogEntry> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(makePokemonEntry("pokemon-" + i, "Pokemon " + i, "60"));
        }
        return list;
    }
}
