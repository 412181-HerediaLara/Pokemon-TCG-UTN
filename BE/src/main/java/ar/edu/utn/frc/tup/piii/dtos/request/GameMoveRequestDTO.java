package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameMoveRequestDTO {
    @NotBlank
    private String userId;
    private Integer attackIndex;
}
