package ar.edu.utn.frc.tup.piii.dtos.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SPEC-AUTH-002
 * Request DTO for user login
 * Contains: username, password
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequestDTO {

    @NotBlank
    @Size(min = 1, max = 50)
    private String username;

    @NotBlank
    private String password;
}
