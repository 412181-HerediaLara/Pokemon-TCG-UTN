package ar.edu.utn.frc.tup.piii.domains.model;

import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002, SPEC-AUTH-003
 * User entity - Persistent global account of the player
 * JPA Entity mapped to 'users' table
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {
    private String userId;
    private String username;
    private String password;
    private String imgUrl;
    private boolean active;
    private Date creationDate;
    private UserRole role = UserRole.PLAYER;
    private int failedLoginAttempts = 0;
    private LocalDateTime lockedUntil;

    public String getId() {
        return userId;
    }
}
