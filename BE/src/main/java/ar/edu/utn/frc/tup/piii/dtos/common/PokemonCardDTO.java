package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PokemonCardDTO {
    private String id;
    private String name;
    private String supertype;
    private String rarity;
    private int hp;
    private List<String> types;
    private String stage;
    private List<AttackDTO> attacks;
    private List<String> retreatCost;
    private int convertedRetreatCost;
}
