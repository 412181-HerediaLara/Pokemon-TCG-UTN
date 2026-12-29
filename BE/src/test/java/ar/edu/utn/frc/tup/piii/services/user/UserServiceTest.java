package ar.edu.utn.frc.tup.piii.services.user;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UpdateProfileRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.utils.auth.PasswordValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordValidator passwordValidator;

    @InjectMocks
    private UserService userService;

    private UserEntity existingUser;

    @BeforeEach
    void setUp() {
        existingUser = new UserEntity();
        existingUser.setId("user-1");
        existingUser.setUsername("oldUsername");
        existingUser.setEmail("old@example.com");
        existingUser.setPasswordHash("hashedPassword");
        existingUser.setActive(true);
    }

    // ── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_should_returnAllUsers() {
        when(userRepository.findAll()).thenReturn(List.of(existingUser, new UserEntity()));

        List<UserEntity> result = userService.findAll();

        assertEquals(2, result.size());
    }

    @Test
    void findAll_should_returnEmptyList_when_noUsers() {
        when(userRepository.findAll()).thenReturn(Collections.emptyList());

        List<UserEntity> result = userService.findAll();

        assertTrue(result.isEmpty());
    }

    // ── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_should_returnUser_when_found() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));

        Optional<UserEntity> result = userService.findById("user-1");

        assertTrue(result.isPresent());
        assertEquals("user-1", result.get().getId());
    }

    @Test
    void findById_should_returnEmpty_when_notFound() {
        when(userRepository.findById("missing")).thenReturn(Optional.empty());

        Optional<UserEntity> result = userService.findById("missing");

        assertTrue(result.isEmpty());
    }

    // ── findByUsername ────────────────────────────────────────────────────────

    @Test
    void findByUsername_should_returnUser_when_found() {
        when(userRepository.findByUsername("oldUsername")).thenReturn(Optional.of(existingUser));

        Optional<UserEntity> result = userService.findByUsername("oldUsername");

        assertTrue(result.isPresent());
        assertEquals("oldUsername", result.get().getUsername());
    }

    @Test
    void findByUsername_should_returnEmpty_when_notFound() {
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        Optional<UserEntity> result = userService.findByUsername("unknown");

        assertTrue(result.isEmpty());
    }

    // ── findByEmail ───────────────────────────────────────────────────────────

    @Test
    void findByEmail_should_returnUser_when_found() {
        when(userRepository.findByEmail("old@example.com")).thenReturn(Optional.of(existingUser));

        Optional<UserEntity> result = userService.findByEmail("old@example.com");

        assertTrue(result.isPresent());
    }

    @Test
    void findByEmail_should_returnEmpty_when_notFound() {
        when(userRepository.findByEmail("none@x.com")).thenReturn(Optional.empty());

        Optional<UserEntity> result = userService.findByEmail("none@x.com");

        assertTrue(result.isEmpty());
    }

    // ── findByActive ──────────────────────────────────────────────────────────

    @Test
    void findByActive_should_returnActiveUsers() {
        when(userRepository.findByActive(true)).thenReturn(List.of(existingUser));

        List<UserEntity> result = userService.findByActive(true);

        assertEquals(1, result.size());
        assertTrue(result.get(0).isActive());
    }

    @Test
    void findByActive_should_returnEmptyList_when_noInactiveUsers() {
        when(userRepository.findByActive(false)).thenReturn(Collections.emptyList());

        List<UserEntity> result = userService.findByActive(false);

        assertTrue(result.isEmpty());
    }

    // ── createUser ────────────────────────────────────────────────────────────

    @Test
    void createUser_should_delegateToRepositoryAndReturnSavedUser() {
        when(userRepository.postUser(existingUser)).thenReturn(existingUser);

        UserEntity result = userService.createUser(existingUser);

        assertNotNull(result);
        assertEquals("user-1", result.getId());
        verify(userRepository).postUser(existingUser);
    }

    // ── updateUser ────────────────────────────────────────────────────────────

    @Test
    void updateUser_should_setIdAndReturnUpdatedUser_when_found() {
        UserEntity incoming = new UserEntity();
        incoming.setUsername("newName");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(incoming);

        UserEntity result = userService.updateUser("user-1", incoming);

        assertNotNull(result);
        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertEquals("user-1", captor.getValue().getId());
    }

    @Test
    void updateUser_should_throwGameException_when_userNotFound() {
        when(userRepository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> userService.updateUser("missing", new UserEntity()));
    }

    // ── deleteUser ────────────────────────────────────────────────────────────

    @Test
    void deleteUser_should_callRepositoryDelete_when_found() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        doNothing().when(userRepository).deleteUser("user-1");

        userService.deleteUser("user-1");

        verify(userRepository).deleteUser("user-1");
    }

    @Test
    void deleteUser_should_throwGameException_when_userNotFound() {
        when(userRepository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(GameException.class, () -> userService.deleteUser("missing"));
    }

    // ── updateProfile – user not found ────────────────────────────────────────

    @Test
    void updateProfile_should_throwGameException_when_userNotFound() {
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();

        GameException ex = assertThrows(GameException.class,
                () -> userService.updateProfile("user-1", req));
        assertEquals("User not found", ex.getMessage());
    }

    // ── updateProfile – username branch ──────────────────────────────────────

    @Test
    void updateProfile_should_updateUsername_when_differentAndAvailable() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsernameAndIdNot("newUsername", "user-1")).thenReturn(false);
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setUsername("newUsername");

        userService.updateProfile("user-1", req);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertEquals("newUsername", captor.getValue().getUsername());
    }

    @Test
    void updateProfile_should_throwGameException_when_usernameAlreadyTaken() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsernameAndIdNot("takenName", "user-1")).thenReturn(true);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setUsername("takenName");

        GameException ex = assertThrows(GameException.class,
                () -> userService.updateProfile("user-1", req));
        assertEquals("Username already taken", ex.getMessage());
    }

    @Test
    void updateProfile_should_skipUsernameCheck_when_usernameNull() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setUsername(null);

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByUsernameAndIdNot(any(), any());
    }

    @Test
    void updateProfile_should_skipUsernameCheck_when_usernameEmpty() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setUsername("");

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByUsernameAndIdNot(any(), any());
    }

    @Test
    void updateProfile_should_skipUsernameCheck_when_usernameSameAsCurrent() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setUsername("oldUsername");

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByUsernameAndIdNot(any(), any());
    }

    // ── updateProfile – email branch ─────────────────────────────────────────

    @Test
    void updateProfile_should_updateEmail_when_differentAndAvailable() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByEmailAndIdNot("new@example.com", "user-1")).thenReturn(false);
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setEmail("new@example.com");

        userService.updateProfile("user-1", req);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertEquals("new@example.com", captor.getValue().getEmail());
    }

    @Test
    void updateProfile_should_throwGameException_when_emailAlreadyInUse() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByEmailAndIdNot("taken@example.com", "user-1")).thenReturn(true);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setEmail("taken@example.com");

        GameException ex = assertThrows(GameException.class,
                () -> userService.updateProfile("user-1", req));
        assertEquals("Email already in use", ex.getMessage());
    }

    @Test
    void updateProfile_should_skipEmailCheck_when_emailNull() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setEmail(null);

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByEmailAndIdNot(any(), any());
    }

    @Test
    void updateProfile_should_skipEmailCheck_when_emailEmpty() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setEmail("");

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByEmailAndIdNot(any(), any());
    }

    @Test
    void updateProfile_should_skipEmailCheck_when_emailSameAsCurrent() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setEmail("old@example.com");

        userService.updateProfile("user-1", req);

        verify(userRepository, never()).existsByEmailAndIdNot(any(), any());
    }

    // ── updateProfile – password branch ──────────────────────────────────────

    @Test
    void updateProfile_should_encodeAndSetPassword_when_passwordValid() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(passwordValidator.validate("ValidPass1!")).thenReturn(null);
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setPassword("ValidPass1!");

        userService.updateProfile("user-1", req);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertNotNull(captor.getValue().getPasswordHash());
        assertNotEquals("hashedPassword", captor.getValue().getPasswordHash());
    }

    @Test
    void updateProfile_should_throwGameException_when_passwordFailsValidation() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(passwordValidator.validate("weak")).thenReturn("Password too weak");
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setPassword("weak");

        GameException ex = assertThrows(GameException.class,
                () -> userService.updateProfile("user-1", req));
        assertEquals("Password too weak", ex.getMessage());
    }

    @Test
    void updateProfile_should_skipPasswordUpdate_when_passwordNull() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setPassword(null);

        userService.updateProfile("user-1", req);

        verify(passwordValidator, never()).validate(any());
    }

    @Test
    void updateProfile_should_skipPasswordUpdate_when_passwordEmpty() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setPassword("");

        userService.updateProfile("user-1", req);

        verify(passwordValidator, never()).validate(any());
    }

    // ── updateProfile – imgUrl branch ─────────────────────────────────────────

    @Test
    void updateProfile_should_setImgUrl_when_imgUrlNotNull() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setImgUrl("http://example.com/avatar.png");

        userService.updateProfile("user-1", req);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertEquals("http://example.com/avatar.png", captor.getValue().getImgUrl());
    }

    @Test
    void updateProfile_should_preserveNullImgUrl_when_imgUrlRequestIsNull() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(existingUser));
        when(userRepository.updateUser(any(UserEntity.class))).thenReturn(existingUser);
        UpdateProfileRequestDTO req = new UpdateProfileRequestDTO();
        req.setImgUrl(null);

        userService.updateProfile("user-1", req);

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).updateUser(captor.capture());
        assertNull(captor.getValue().getImgUrl());
    }
}
