package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.domains.entities.AttackEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.EnergyCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.GameStateEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.PokemonCardEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.TrainerCardEntity;
import ar.edu.utn.frc.tup.piii.domains.model.Attack;
import ar.edu.utn.frc.tup.piii.domains.model.EnergyCard;
import ar.edu.utn.frc.tup.piii.domains.model.PokemonCard;
import ar.edu.utn.frc.tup.piii.domains.model.TrainerCard;
import ar.edu.utn.frc.tup.piii.dtos.common.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.GameStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.ActiveCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PlayerStateDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.PokemonCardDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.modelmapper.Conditions;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;

/**
 * ModelMapper and ObjectMapper configuration class.
 */
@Configuration
public class MappersConfig {

    /**
     * The ModelMapper bean by default.
     * @return the ModelMapper by default.
     */
    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper = new ModelMapper();

        configureGameStateConverter(mapper);
        configureEntityToDomainConverters(mapper);
        configureDomainToEntityConverters(mapper);
        configureDomainToDtoConverters(mapper);
        configureDtoToDomainConverters(mapper);
        configureAttackConverters(mapper);

        return mapper;
    }

    private void configureGameStateConverter(ModelMapper mapper) {
        Converter<GameStateEntity, GameStateDTO> entityToDtoConverter = ctx -> {
            GameStateEntity source = ctx.getSource();
            GameStateDTO dest = ctx.getDestination() != null ? ctx.getDestination() : new GameStateDTO();
            dest.setGameId(source.getGameId());
            dest.setMatchCode(source.getMatchCode());
            dest.setPhase(source.getPhase());
            dest.setTurnPhase(source.getTurnPhase());
            dest.setTurnPlayerId(source.getTurnPlayerId());
            dest.setTurnExpiresAt(source.getTurnExpiresAt());
            dest.setPlayers(new LinkedHashMap<>());
            if (source.getPlayer1Id() != null) {
                dest.getPlayers().put(source.getPlayer1Id(), buildEmptyPlayerState(source.getPlayer1Id()));
            }
            if (source.getPlayer2Id() != null) {
                dest.getPlayers().put(source.getPlayer2Id(), buildEmptyPlayerState(source.getPlayer2Id()));
            }
            if (source.getActiveStadium() != null) {
                dest.setStadium(mapper.map(source.getActiveStadium(), ActiveCardDTO.class));
            }
            return dest;
        };
        mapper.addConverter(entityToDtoConverter, GameStateEntity.class, GameStateDTO.class);
    }

    private PlayerStateDTO buildEmptyPlayerState(String playerId) {
        return PlayerStateDTO.builder()
                .playerId(playerId)
                .userId(playerId)
                .activePokemon(null)
                .hand(java.util.List.of())
                .bench(java.util.List.of())
                .deckCardIds(java.util.List.of())
                .prizeCardIds(java.util.List.of())
                .discardPile(java.util.List.of())
                .build();
    }

    private void configureEntityToDomainConverters(ModelMapper mapper) {
        mapper.addConverter(ctx -> {
            PokemonCardEntity s = ctx.getSource();
            PokemonCard d = new PokemonCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setHp(s.getHp());
            d.setTypes(s.getTypes());
            d.setStage(s.getStage());
            d.setEvolvesFrom(s.getEvolvesFrom());
            d.setRetreatCost(s.getRetreatCost());
            d.setConvertedRetreatCost(s.getConvertedRetreatCost());
            d.setAttacks(s.getAttacks() != null
                    ? s.getAttacks().stream()
                      .map(a -> mapper.map(a, Attack.class))
                      .toList()
                    : null);
            return d;
        }, PokemonCardEntity.class, PokemonCard.class);

        mapper.addConverter(ctx -> {
            EnergyCardEntity s = ctx.getSource();
            EnergyCard d = new EnergyCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEnergyType(s.getEnergyType());
            return d;
        }, EnergyCardEntity.class, EnergyCard.class);

        mapper.addConverter(ctx -> {
            TrainerCardEntity s = ctx.getSource();
            TrainerCard d = new TrainerCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEffectType(s.getEffectType());
            d.setText(s.getText());
            return d;
        }, TrainerCardEntity.class, TrainerCard.class);
    }

    private void configureDomainToEntityConverters(ModelMapper mapper) {
        mapper.addConverter(ctx -> {
            PokemonCard s = ctx.getSource();
            PokemonCardEntity d = new PokemonCardEntity();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setHp(s.getHp());
            d.setTypes(s.getTypes());
            d.setStage(s.getStage());
            d.setRetreatCost(s.getRetreatCost());
            d.setConvertedRetreatCost(s.getConvertedRetreatCost());
            d.setAttacks(s.getAttacks() != null
                    ? s.getAttacks().stream()
                      .map(a -> mapper.map(a, AttackEntity.class))
                      .toList()
                    : null);
            return d;
        }, PokemonCard.class, PokemonCardEntity.class);

        mapper.addConverter(ctx -> {
            EnergyCard s = ctx.getSource();
            EnergyCardEntity d = new EnergyCardEntity();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEnergyType(s.getEnergyType());
            return d;
        }, EnergyCard.class, EnergyCardEntity.class);

        mapper.addConverter(ctx -> {
            TrainerCard s = ctx.getSource();
            TrainerCardEntity d = new TrainerCardEntity();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEffectType(s.getEffectType());
            d.setText(s.getText());
            return d;
        }, TrainerCard.class, TrainerCardEntity.class);
    }

    private void configureDomainToDtoConverters(ModelMapper mapper) {
        mapper.addConverter(ctx -> {
            PokemonCard s = ctx.getSource();
            CardDTO d = new CardDTO();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setSupertype("POKEMON");
            d.setRarity(s.getRarity());
            d.setHp(s.getHp());
            d.setTypes(s.getTypes());
            d.setStage(s.getStage());
            d.setEvolvesFrom(s.getEvolvesFrom());
            d.setAttacks(s.getAttacks() != null
                    ? s.getAttacks().stream()
                      .map(a -> mapper.map(a, AttackDTO.class))
                      .toList()
                    : null);
            d.setRetreatCost(s.getConvertedRetreatCost());
            return d;
        }, PokemonCard.class, CardDTO.class);

        mapper.addConverter(ctx -> {
            EnergyCard s = ctx.getSource();
            CardDTO d = new CardDTO();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setSupertype("ENERGY");
            d.setRarity(s.getRarity());
            d.setEnergyType(s.getEnergyType() != null ? s.getEnergyType().name() : null);
            return d;
        }, EnergyCard.class, CardDTO.class);

        mapper.addConverter(ctx -> {
            TrainerCard s = ctx.getSource();
            CardDTO d = new CardDTO();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setSupertype("TRAINER");
            d.setRarity(s.getRarity());
            d.setEffectType(s.getEffectType() != null ? s.getEffectType().name() : null);
            d.setText(s.getText());
            return d;
        }, TrainerCard.class, CardDTO.class);
    }

    private void configureDtoToDomainConverters(ModelMapper mapper) {
        mapper.addConverter(ctx -> {
            PokemonCardDTO s = ctx.getSource();
            PokemonCard d = new PokemonCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setHp(s.getHp());
            d.setTypes(s.getTypes());
            d.setStage(s.getStage());
            d.setAttacks(s.getAttacks() != null
                    ? s.getAttacks().stream()
                      .map(a -> mapper.map(a, Attack.class))
                      .toList()
                    : null);
            d.setRetreatCost(s.getRetreatCost());
            d.setConvertedRetreatCost(s.getConvertedRetreatCost());
            return d;
        }, PokemonCardDTO.class, PokemonCard.class);

        mapper.addConverter(ctx -> {
            CardDTO s = ctx.getSource();
            EnergyCard d = new EnergyCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEnergyType(ar.edu.utn.frc.tup.piii.domains.enums.EnergyType.valueOf(s.getEnergyType()));
            return d;
        }, CardDTO.class, EnergyCard.class);

        mapper.addConverter(ctx -> {
            CardDTO s = ctx.getSource();
            TrainerCard d = new TrainerCard();
            d.setId(s.getId());
            d.setName(s.getName());
            d.setRarity(s.getRarity());
            d.setEffectType(ar.edu.utn.frc.tup.piii.domains.enums.TrainerEffectType.valueOf(s.getEffectType()));
            d.setText(s.getText());
            return d;
        }, CardDTO.class, TrainerCard.class);
    }

    private void configureAttackConverters(ModelMapper mapper) {
        // AttackEntity <-> Attack
        mapper.addConverter(ctx -> {
            AttackEntity s = ctx.getSource();
            Attack d = new Attack();
            d.setName(s.getName());
            d.setBaseDamage(s.getBaseDamage());
            d.setText(s.getText());
            d.setEnergyCost(s.getEnergyCost());
            return d;
        }, AttackEntity.class, Attack.class);

        mapper.addConverter(ctx -> {
            Attack s = ctx.getSource();
            AttackEntity d = new AttackEntity();
            d.setName(s.getName());
            d.setBaseDamage(s.getBaseDamage());
            d.setText(s.getText());
            d.setEnergyCost(s.getEnergyCost());
            return d;
        }, Attack.class, AttackEntity.class);

        // AttackDTO <-> Attack
        mapper.addConverter(ctx -> {
            AttackDTO s = ctx.getSource();
            Attack d = new Attack();
            d.setName(s.getName());
            d.setBaseDamage(s.getBaseDamage());
            d.setText(s.getText());
            d.setEnergyCost(s.getEnergyCost());
            return d;
        }, AttackDTO.class, Attack.class);

        mapper.addConverter(ctx -> {
            Attack s = ctx.getSource();
            AttackDTO d = new AttackDTO();
            d.setName(s.getName());
            d.setBaseDamage(s.getBaseDamage());
            d.setText(s.getText());
            d.setEnergyCost(s.getEnergyCost());
            return d;
        }, Attack.class, AttackDTO.class);
    }

    /**
     * The ModelMapper bean to merge objects.
     * @return the ModelMapper to use in updates.
     */
    @Bean("mergerMapper")
    public ModelMapper mergerMapper() {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration()
                .setPropertyCondition(Conditions.isNotNull());
        return mapper;
    }

    /**
     * The ObjectMapper bean.
     * @return the ObjectMapper with JavaTimeModule included.
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        return objectMapper;
    }

}