package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.domains.entities.*;
import ar.edu.utn.frc.tup.piii.domains.enums.*;
import ar.edu.utn.frc.tup.piii.domains.model.*;
import ar.edu.utn.frc.tup.piii.dtos.common.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MappersConfigTest {

    private MappersConfig config;
    private ModelMapper modelMapper;

    @BeforeEach
    void setUp() {
        config = new MappersConfig();
        modelMapper = config.modelMapper();
    }

    @Test
    void modelMapper_beanCreated() {
        assertNotNull(modelMapper);
    }

    @Test
    void mergerMapper_beanCreated() {
        ModelMapper merger = config.mergerMapper();
        assertNotNull(merger);
    }

    @Test
    void objectMapper_beanCreated() {
        ObjectMapper om = config.objectMapper();
        assertNotNull(om);
        assertTrue(om.getRegisteredModuleIds().stream()
                .anyMatch(id -> id.toString().contains("JavaTimeModule")));
    }

    @Test
    void gameStateEntity_to_GameStateDTO_full() {
        GameStateEntity entity = new GameStateEntity();
        entity.setGameId("game1");
        entity.setMatchCode("ABC123");
        entity.setPhase(GamePhase.ACTIVE_PLAY);
        entity.setTurnPhase(TurnPhase.MAIN_ACTION);
        entity.setTurnPlayerId("player1");
        entity.setTurnExpiresAt(Instant.parse("2026-06-27T10:00:00Z"));
        entity.setPlayer1Id("user1");
        entity.setPlayer2Id("user2");

        ActiveCardEntity stadium = new ActiveCardEntity();
        stadium.setInstanceId("st1");
        entity.setActiveStadium(stadium);

        GameStateDTO dto = modelMapper.map(entity, GameStateDTO.class);

        assertEquals("game1", dto.getGameId());
        assertEquals("ABC123", dto.getMatchCode());
        assertEquals(GamePhase.ACTIVE_PLAY, dto.getPhase());
        assertEquals(TurnPhase.MAIN_ACTION, dto.getTurnPhase());
        assertEquals("player1", dto.getTurnPlayerId());
        assertNotNull(dto.getTurnExpiresAt());
        assertNotNull(dto.getPlayers());
        assertEquals(2, dto.getPlayers().size());
        assertTrue(dto.getPlayers().containsKey("user1"));
        assertTrue(dto.getPlayers().containsKey("user2"));
        assertNotNull(dto.getStadium());
    }

    @Test
    void gameStateEntity_to_GameStateDTO_nullStadium() {
        GameStateEntity entity = new GameStateEntity();
        entity.setGameId("game1");
        entity.setPhase(GamePhase.ACTIVE_PLAY);
        entity.setTurnPhase(TurnPhase.MAIN_ACTION);
        entity.setPlayer1Id("user1");

        GameStateDTO dto = modelMapper.map(entity, GameStateDTO.class);

        assertNull(dto.getStadium());
    }

    @Test
    void gameStateEntity_to_GameStateDTO_nullPlayers() {
        GameStateEntity entity = new GameStateEntity();
        entity.setGameId("game1");
        entity.setPhase(GamePhase.ACTIVE_PLAY);
        entity.setTurnPhase(TurnPhase.MAIN_ACTION);

        GameStateDTO dto = modelMapper.map(entity, GameStateDTO.class);

        assertNotNull(dto.getPlayers());
        assertTrue(dto.getPlayers().isEmpty());
    }

    @Test
    void pokemonCardEntity_to_PokemonCard() {
        AttackEntity attackEntity = new AttackEntity();
        attackEntity.setName("Tackle");
        attackEntity.setBaseDamage(10);
        attackEntity.setEnergyCost(Map.of("COLORLESS", 1));

        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("p1");
        entity.setName("Pikachu");
        entity.setRarity("Common");
        entity.setHp(60);
        entity.setTypes(List.of("ELECTRIC"));
        entity.setStage("BASIC");
        entity.setEvolvesFrom(null);
        entity.setRetreatCost(List.of("COLORLESS"));
        entity.setConvertedRetreatCost(1);
        entity.setAttacks(List.of(attackEntity));

        PokemonCard card = modelMapper.map(entity, PokemonCard.class);

        assertEquals("p1", card.getId());
        assertEquals("Pikachu", card.getName());
        assertEquals(60, card.getHp());
        assertEquals("BASIC", card.getStage());
        assertEquals(1, card.getAttacks().size());
        assertEquals("Tackle", card.getAttacks().get(0).getName());
        assertEquals(1, card.getConvertedRetreatCost());
    }

    @Test
    void pokemonCardEntity_to_PokemonCard_nullAttacks() {
        PokemonCardEntity entity = new PokemonCardEntity();
        entity.setId("p1");
        entity.setName("Pikachu");

        PokemonCard card = modelMapper.map(entity, PokemonCard.class);

        assertNull(card.getAttacks());
    }

    @Test
    void energyCardEntity_to_EnergyCard() {
        EnergyCardEntity entity = new EnergyCardEntity();
        entity.setId("e1");
        entity.setName("Fire Energy");
        entity.setEnergyType(EnergyType.FIRE);

        EnergyCard card = modelMapper.map(entity, EnergyCard.class);

        assertEquals("e1", card.getId());
        assertEquals("Fire Energy", card.getName());
        assertEquals(EnergyType.FIRE, card.getEnergyType());
    }

    @Test
    void trainerCardEntity_to_TrainerCard() {
        TrainerCardEntity entity = new TrainerCardEntity();
        entity.setId("t1");
        entity.setName("Potion");
        entity.setEffectType(TrainerEffectType.ITEM);
        entity.setText("Heal 20 damage");

        TrainerCard card = modelMapper.map(entity, TrainerCard.class);

        assertEquals("t1", card.getId());
        assertEquals("Potion", card.getName());
        assertEquals(TrainerEffectType.ITEM, card.getEffectType());
        assertEquals("Heal 20 damage", card.getText());
    }

    @Test
    void pokemonCard_to_CardDTO() {
        Attack attack = Attack.builder()
                .name("Thunderbolt")
                .baseDamage(50)
                .energyCost(Map.of("ELECTRIC", 2))
                .build();

        PokemonCard card = new PokemonCard();
        card.setId("p1");
        card.setName("Pikachu");
        card.setRarity("Common");
        card.setHp(60);
        card.setTypes(List.of("ELECTRIC"));
        card.setStage("BASIC");
        card.setAttacks(List.of(attack));
        card.setConvertedRetreatCost(1);

        CardDTO dto = modelMapper.map(card, CardDTO.class);

        assertEquals("p1", dto.getId());
        assertEquals("Pikachu", dto.getName());
        assertEquals("POKEMON", dto.getSupertype());
        assertEquals(60, dto.getHp());
        assertEquals("BASIC", dto.getStage());
        assertEquals(1, dto.getAttacks().size());
        assertEquals(1, dto.getRetreatCost());
    }

    @Test
    void energyCard_to_CardDTO() {
        EnergyCard card = new EnergyCard();
        card.setId("e1");
        card.setName("Fire Energy");
        card.setEnergyType(EnergyType.FIRE);

        CardDTO dto = modelMapper.map(card, CardDTO.class);

        assertEquals("e1", dto.getId());
        assertEquals("Fire Energy", dto.getName());
        assertEquals("ENERGY", dto.getSupertype());
        assertEquals("FIRE", dto.getEnergyType());
    }

    @Test
    void pokemonCardDTO_to_PokemonCard() {
        AttackDTO attackDTO = AttackDTO.builder()
                .name("Scratch")
                .baseDamage(20)
                .build();

        PokemonCardDTO dto = PokemonCardDTO.builder()
                .id("p1")
                .name("Meowth")
                .hp(50)
                .stage("BASIC")
                .attacks(List.of(attackDTO))
                .retreatCost(List.of("COLORLESS"))
                .convertedRetreatCost(1)
                .build();

        PokemonCard card = modelMapper.map(dto, PokemonCard.class);

        assertEquals("p1", card.getId());
        assertEquals("Meowth", card.getName());
        assertEquals(50, card.getHp());
        assertEquals(1, card.getAttacks().size());
        assertEquals("Scratch", card.getAttacks().get(0).getName());
        assertEquals(1, card.getConvertedRetreatCost());
    }

    @Test
    void cardDTO_to_EnergyCard() {
        CardDTO dto = CardDTO.builder()
                .id("e1")
                .name("Water Energy")
                .energyType("WATER")
                .build();

        EnergyCard card = modelMapper.map(dto, EnergyCard.class);

        assertEquals("e1", card.getId());
        assertEquals("Water Energy", card.getName());
        assertEquals(EnergyType.WATER, card.getEnergyType());
    }

    @Test
    void cardDTO_to_TrainerCard() {
        CardDTO dto = CardDTO.builder()
                .id("t1")
                .name("Professor's Research")
                .effectType("SUPPORTER")
                .text("Discard hand, draw 7")
                .build();

        TrainerCard card = modelMapper.map(dto, TrainerCard.class);

        assertEquals("t1", card.getId());
        assertEquals("Professor's Research", card.getName());
        assertEquals(TrainerEffectType.SUPPORTER, card.getEffectType());
        assertEquals("Discard hand, draw 7", card.getText());
    }

    @Test
    void attackEntity_to_Attack() {
        AttackEntity entity = new AttackEntity();
        entity.setName("Fire Spin");
        entity.setBaseDamage(80);
        entity.setText("Discard 2 Fire Energy");
        entity.setEnergyCost(Map.of("FIRE", 3));

        Attack attack = modelMapper.map(entity, Attack.class);

        assertEquals("Fire Spin", attack.getName());
        assertEquals(80, attack.getBaseDamage());
        assertEquals("Discard 2 Fire Energy", attack.getText());
        assertEquals(3, attack.getEnergyCost().get("FIRE"));
    }

    @Test
    void attack_to_AttackDTO() {
        Attack attack = Attack.builder()
                .name("Quick Attack")
                .baseDamage(30)
                .text("+10 damage")
                .energyCost(Map.of("COLORLESS", 2))
                .build();

        AttackDTO dto = modelMapper.map(attack, AttackDTO.class);

        assertEquals("Quick Attack", dto.getName());
        assertEquals(30, dto.getBaseDamage());
        assertEquals("+10 damage", dto.getText());
        assertEquals(2, dto.getEnergyCost().get("COLORLESS"));
    }

    @Test
    void attackDTO_to_Attack() {
        AttackDTO dto = AttackDTO.builder()
                .name("Hydro Pump")
                .baseDamage(100)
                .text("Powerful water attack")
                .energyCost(Map.of("WATER", 3))
                .build();

        Attack attack = modelMapper.map(dto, Attack.class);

        assertEquals("Hydro Pump", attack.getName());
        assertEquals(100, attack.getBaseDamage());
        assertEquals("WATER", attack.getEnergyCost().keySet().iterator().next());
    }

    @Test
    void attack_to_AttackEntity() {
        Attack attack = Attack.builder()
                .name("Thunder")
                .baseDamage(110)
                .energyCost(Map.of("ELECTRIC", 3))
                .build();

        AttackEntity entity = modelMapper.map(attack, AttackEntity.class);

        assertEquals("Thunder", entity.getName());
        assertEquals(110, entity.getBaseDamage());
    }

    @Test
    void energyCardEntity_to_EnergyCard_nullEnergyType() {
        EnergyCardEntity entity = new EnergyCardEntity();
        entity.setId("e1");
        entity.setName("Custom Energy");

        EnergyCard card = modelMapper.map(entity, EnergyCard.class);

        assertNull(card.getEnergyType());
    }

    @Test
    void buildEmptyPlayerState_createsValidDTO() {
        GameStateEntity entity = new GameStateEntity();
        entity.setGameId("g1");
        entity.setPhase(GamePhase.ACTIVE_PLAY);
        entity.setTurnPhase(TurnPhase.MAIN_ACTION);
        entity.setPlayer1Id("user1");
        entity.setPlayer2Id("user2");

        GameStateDTO dto = modelMapper.map(entity, GameStateDTO.class);
        PlayerStateDTO p1 = dto.getPlayers().get("user1");

        assertEquals("user1", p1.getPlayerId());
        assertEquals("user1", p1.getUserId());
        assertNull(p1.getActivePokemon());
        assertNotNull(p1.getHand());
        assertNotNull(p1.getBench());
        assertNotNull(p1.getDeckCardIds());
        assertNotNull(p1.getPrizeCardIds());
        assertNotNull(p1.getDiscardPile());
    }
}
