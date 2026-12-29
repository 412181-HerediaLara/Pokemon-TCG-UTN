package ar.edu.utn.frc.tup.piii.dtos.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CardCatalogEntry {

    private String id;
    private String name;
    private String supertype;
    private List<String> subtypes;
    private String hp;
    private List<String> types;
    private String evolvesFrom;
    private List<ApiAttack> attacks;
    private List<ApiWeakness> weaknesses;
    private List<ApiResistance> resistances;
    private List<String> retreatCost;
    private int convertedRetreatCost;
    private String rarity;
    private ApiImages images;
    private String number;
    private String artist;
    private String flavorText;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ApiAttack {
        private String name;
        private String text;
        private String damage;
        private int convertedEnergyCost;
        private List<String> cost;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ApiImages {
        private String small;
        private String large;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ApiWeakness {
        private String type;
        private String value;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ApiResistance {
        private String type;
        private String value;
    }
}
