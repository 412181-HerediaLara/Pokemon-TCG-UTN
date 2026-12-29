package ar.edu.utn.frc.tup.piii.utils.mapper;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import ar.edu.utn.frc.tup.piii.domains.model.User;
import ar.edu.utn.frc.tup.piii.dtos.common.RegisterRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the static utility class {@link UserMapper}.
 * No Spring context or mocks needed — all methods are pure functions.
 */
class UserMapperTest {

    // ======================================================================
    // toDTO(User) — domain model → DTO
    // ======================================================================

    @Test
    void toDTO_fromUser_should_returnNull_when_userIsNull() {
        assertNull(UserMapper.toDTO((User) null));
    }

    @Test
    void toDTO_fromUser_should_mapAllFields_when_userIsNotNull() {
        Date now = new Date();
        User user = new User();
        user.setUserId("u-123");
        user.setUsername("pikachu");
        user.setImgUrl("https://img.example.com/pikachu.png");
        user.setActive(true);
        user.setCreationDate(now);
        user.setRole(UserRole.ADMIN);

        UserDTO dto = UserMapper.toDTO(user);

        assertNotNull(dto);
        assertEquals("u-123", dto.getUserId());
        assertEquals("pikachu", dto.getUsername());
        assertEquals("https://img.example.com/pikachu.png", dto.getImgUrl());
        assertTrue(dto.isActive());
        assertEquals(now, dto.getCreationDate());
        assertEquals(UserRole.ADMIN, dto.getRole());
    }

    @Test
    void toDTO_fromUser_should_mapInactiveUser() {
        User user = new User();
        user.setUserId("u-456");
        user.setUsername("misty");
        user.setActive(false);
        user.setRole(UserRole.PLAYER);

        UserDTO dto = UserMapper.toDTO(user);

        assertNotNull(dto);
        assertFalse(dto.isActive());
        assertEquals(UserRole.PLAYER, dto.getRole());
    }

    // ======================================================================
    // toDTO(UserEntity) — JPA entity → DTO
    // ======================================================================

    @Test
    void toDTO_fromUserEntity_should_returnNull_when_entityIsNull() {
        assertNull(UserMapper.toDTO((UserEntity) null));
    }

    @Test
    void toDTO_fromUserEntity_should_mapAllFields_when_entityIsNotNull() {
        Date now = new Date();
        UserEntity entity = new UserEntity();
        entity.setId("e-001");
        entity.setUsername("brock");
        entity.setPasswordHash("hashed");
        entity.setImgUrl("https://img.example.com/brock.png");
        entity.setActive(true);
        entity.setCreationDate(now);
        entity.setRole(UserRole.MODERATOR);

        UserDTO dto = UserMapper.toDTO(entity);

        assertNotNull(dto);
        assertEquals("e-001", dto.getUserId());
        assertEquals("brock", dto.getUsername());
        assertEquals("https://img.example.com/brock.png", dto.getImgUrl());
        assertTrue(dto.isActive());
        assertEquals(now, dto.getCreationDate());
        assertEquals(UserRole.MODERATOR, dto.getRole());
    }

    // ======================================================================
    // toEntity(UserDTO) — DTO → JPA entity
    // ======================================================================

    @Test
    void toEntity_fromUserDTO_should_returnNull_when_dtoIsNull() {
        assertNull(UserMapper.toEntity((UserDTO) null));
    }

    @Test
    void toEntity_fromUserDTO_should_mapAllFields_when_dtoIsNotNull() {
        Date now = new Date();
        UserDTO dto = new UserDTO();
        dto.setUserId("u-789");
        dto.setUsername("ash");
        dto.setImgUrl("https://img.example.com/ash.png");
        dto.setActive(true);
        dto.setCreationDate(now);
        dto.setRole(UserRole.PLAYER);

        UserEntity entity = UserMapper.toEntity(dto);

        assertNotNull(entity);
        assertEquals("u-789", entity.getId());
        assertEquals("ash", entity.getUsername());
        assertEquals("https://img.example.com/ash.png", entity.getImgUrl());
        assertTrue(entity.isActive());
        assertEquals(now, entity.getCreationDate());
        assertEquals(UserRole.PLAYER, entity.getRole());
        assertEquals(0, entity.getFailedLoginAttempts());
        assertNull(entity.getLockedUntil());
    }

    @Test
    void toEntity_fromUserDTO_should_defaultRoleToPlayer_when_roleIsNull() {
        UserDTO dto = new UserDTO();
        dto.setUserId("u-999");
        dto.setUsername("gary");
        dto.setRole(null);

        UserEntity entity = UserMapper.toEntity(dto);

        assertNotNull(entity);
        assertEquals(UserRole.PLAYER, entity.getRole());
    }

    @Test
    void toEntity_fromUserDTO_should_keepExplicitRole_when_roleIsProvided() {
        UserDTO dto = new UserDTO();
        dto.setUserId("u-admin");
        dto.setUsername("prof_oak");
        dto.setRole(UserRole.ADMIN);

        UserEntity entity = UserMapper.toEntity(dto);

        assertEquals(UserRole.ADMIN, entity.getRole());
    }

    // ======================================================================
    // toEntity(User) — domain model → JPA entity
    // ======================================================================

    @Test
    void toEntity_fromUser_should_returnNull_when_userIsNull() {
        assertNull(UserMapper.toEntity((User) null));
    }

    @Test
    void toEntity_fromUser_should_mapAllFields_including_passwordAndLock() {
        Date now = new Date();
        LocalDateTime lockTime = LocalDateTime.now().plusMinutes(30);

        User user = new User();
        user.setUserId("u-model-1");
        user.setUsername("nurse_joy");
        user.setPassword("secret-hash");
        user.setImgUrl("https://img.example.com/nurse_joy.png");
        user.setActive(true);
        user.setCreationDate(now);
        user.setRole(UserRole.MODERATOR);
        user.setFailedLoginAttempts(3);
        user.setLockedUntil(lockTime);

        UserEntity entity = UserMapper.toEntity(user);

        assertNotNull(entity);
        assertEquals("u-model-1", entity.getId());
        assertEquals("nurse_joy", entity.getUsername());
        assertEquals("secret-hash", entity.getPasswordHash());
        assertEquals("https://img.example.com/nurse_joy.png", entity.getImgUrl());
        assertTrue(entity.isActive());
        assertEquals(now, entity.getCreationDate());
        assertEquals(UserRole.MODERATOR, entity.getRole());
        assertEquals(3, entity.getFailedLoginAttempts());
        assertEquals(lockTime, entity.getLockedUntil());
    }

    @Test
    void toEntity_fromUser_should_defaultRoleToPlayer_when_roleIsNull() {
        User user = new User();
        user.setUserId("u-norole");
        user.setUsername("team_rocket");
        user.setRole(null);

        UserEntity entity = UserMapper.toEntity(user);

        assertNotNull(entity);
        assertEquals(UserRole.PLAYER, entity.getRole());
    }

    // ======================================================================
    // toDTOList(List<UserEntity>)
    // ======================================================================

    @Test
    void toDTOList_should_returnEmptyList_when_entityListIsNull() {
        List<UserDTO> result = UserMapper.toDTOList(null);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void toDTOList_should_returnEmptyList_when_entityListIsEmpty() {
        List<UserDTO> result = UserMapper.toDTOList(Collections.emptyList());

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void toDTOList_should_mapEachEntity_when_listHasElements() {
        UserEntity e1 = new UserEntity();
        e1.setId("id-1");
        e1.setUsername("user1");
        e1.setRole(UserRole.PLAYER);

        UserEntity e2 = new UserEntity();
        e2.setId("id-2");
        e2.setUsername("user2");
        e2.setRole(UserRole.ADMIN);

        List<UserDTO> result = UserMapper.toDTOList(List.of(e1, e2));

        assertEquals(2, result.size());
        assertEquals("id-1", result.get(0).getUserId());
        assertEquals("user1", result.get(0).getUsername());
        assertEquals("id-2", result.get(1).getUserId());
        assertEquals("user2", result.get(1).getUsername());
    }

    // ======================================================================
    // toEntity(RegisterRequestDTO, userId, passwordHash) → User domain model
    // ======================================================================

    @Test
    void toEntity_fromRegisterRequestWithUserId_should_returnNull_when_requestIsNull() {
        assertNull(UserMapper.toEntity((RegisterRequestDTO) null, "uid-1", "hash"));
    }

    @Test
    void toEntity_fromRegisterRequestWithUserId_should_buildUser_when_requestIsValid() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .username("misty")
                .email("misty@cerulean.gym")
                .password("rawpass")
                .build();

        User user = UserMapper.toEntity(request, "uid-misty", "bcrypt-hash");

        assertNotNull(user);
        assertEquals("uid-misty", user.getUserId());
        assertEquals("misty", user.getUsername());
        assertEquals("bcrypt-hash", user.getPassword());
        assertNull(user.getImgUrl());
        assertTrue(user.isActive());
        assertNotNull(user.getCreationDate());
        assertEquals(UserRole.PLAYER, user.getRole());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    // ======================================================================
    // toEntity(RegisterRequestDTO, passwordHash) → UserEntity
    // ======================================================================

    @Test
    void toEntity_fromRegisterRequestWithPasswordHash_should_returnNull_when_requestIsNull() {
        assertNull(UserMapper.toEntity((RegisterRequestDTO) null, "hash-only"));
    }

    @Test
    void toEntity_fromRegisterRequestWithPasswordHash_should_buildUserEntity_when_requestIsValid() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .username("brock")
                .email("brock@pewter.gym")
                .password("rawpass")
                .build();

        UserEntity entity = UserMapper.toEntity(request, "bcrypt-brock");

        assertNotNull(entity);
        assertEquals("brock", entity.getUsername());
        assertEquals("bcrypt-brock", entity.getPasswordHash());
        assertEquals("brock@pewter.gym", entity.getEmail());
        assertTrue(entity.isActive());
        assertNotNull(entity.getCreationDate());
        assertEquals(UserRole.PLAYER, entity.getRole());
        assertEquals(0, entity.getFailedLoginAttempts());
    }
}
