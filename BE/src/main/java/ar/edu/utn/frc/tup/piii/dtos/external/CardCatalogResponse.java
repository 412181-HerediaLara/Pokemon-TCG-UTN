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
public class CardCatalogResponse {

    private List<CardCatalogEntry> data;
    private int page;
    private int pageSize;
    private int count;
    private int totalCount;
}
