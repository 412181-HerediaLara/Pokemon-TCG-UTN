package ar.edu.utn.frc.tup.piii.dtos.common;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SwitchRequestDTO {
    @NotBlank
    private String userId;
    @NotBlank
    private String benchTargetInstanceId;
}
