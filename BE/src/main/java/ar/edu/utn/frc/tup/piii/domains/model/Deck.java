package ar.edu.utn.frc.tup.piii.domains.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Deck {

    @Size(max = 36)
    private String id;

    @NotBlank
    private String name;

    @NotBlank
    private String userId;

    @NotNull
    @Size(min = 60, max = 60)
    private List<String> staticCardIds;

    public int getCardCount() {
        return staticCardIds != null ? staticCardIds.size() : 0;
    }

}
