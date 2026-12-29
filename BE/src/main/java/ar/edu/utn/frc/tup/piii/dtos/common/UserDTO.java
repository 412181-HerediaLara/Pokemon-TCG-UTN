package ar.edu.utn.frc.tup.piii.dtos.common;

import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
/**
 * SPEC-AUTH-001, SPEC-AUTH-002
 * Data Transfer Object for User
 * Used in REST responses (excludes passwordHash)
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
    private String userId;
    private String username;
    private String imgUrl;
    private boolean active;
    private Date creationDate;
    private UserRole role;
}