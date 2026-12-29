package ar.edu.utn.frc.tup.piii.domains.entities;

import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002, SPEC-AUTH-003
 * User entity - Persistent global account of the player
 * JPA Entity mapped to 'users' table
 */
@Entity
@Table(name="user")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UserEntity {
    @Id
    @UuidGenerator
    @Column(name = "user_id", length = 36, nullable = false)
    private String id;

    @Column(unique = true, nullable = false)
    @NotNull
    private String username;

    @Column(nullable = false)
    @NotNull
    private String passwordHash;

    @Column(unique=true)
    @Email
    private String email;

    @Column(name="img_url")
    private String imgUrl;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Date creationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role = UserRole.PLAYER;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "user_id")
    private List<DeckEntity> decks = new ArrayList<>();

    @Column(name = "recovery_code", length = 6)
    private String recoveryCode;

    @Column(name = "recovery_code_expiration")
    private LocalDateTime recoveryCodeExpiration;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
