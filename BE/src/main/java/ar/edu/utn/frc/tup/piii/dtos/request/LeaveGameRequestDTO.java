package ar.edu.utn.frc.tup.piii.dtos.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeaveGameRequestDTO {
    @NotNull
    private String userId;
}
