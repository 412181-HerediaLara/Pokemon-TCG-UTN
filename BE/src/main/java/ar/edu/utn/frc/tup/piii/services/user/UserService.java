package ar.edu.utn.frc.tup.piii.services.user;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UpdateProfileRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.utils.auth.PasswordValidator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002
 * Service for user management operations
 * Methods: findAll(), findById(), findByUsername(), findByEmail(), findByActive(), createUser(), updateUser(), deleteUser()
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordValidator passwordValidator;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordValidator passwordValidator) {
        this.userRepository = userRepository;
        this.passwordValidator = passwordValidator;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public List<UserEntity> findAll() {
        return userRepository.findAll();
    }

    public Optional<UserEntity> findById(String id) {
        return userRepository.findById(id);
    }

    public Optional<UserEntity> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<UserEntity> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<UserEntity> findByActive(boolean active) {
        return userRepository.findByActive(active);
    }

    public UserEntity createUser(UserEntity user) {
        return userRepository.postUser(user);
    }

    @Transactional
    public UserEntity updateUser(String id, UserEntity user) {
        Optional<UserEntity> existing = userRepository.findById(id);
        if (existing.isEmpty()) {
            throw new GameException();
        }
        // ensure consistency
        user.setId(id);
        return userRepository.updateUser(user);
    }

    @Transactional
    public void deleteUser(String id) {
        Optional<UserEntity> existing = userRepository.findById(id);
        if (existing.isEmpty()) {
            throw new GameException();
        }
        userRepository.deleteUser(id);
    }

    @Transactional
    public UserEntity updateProfile(String userId, UpdateProfileRequestDTO request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new GameException("User not found"));

        if (request.getUsername() != null && !request.getUsername().isEmpty()
                && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsernameAndIdNot(request.getUsername(), userId)) {
                throw new GameException("Username already taken");
            }
            user.setUsername(request.getUsername());
        }

        if (request.getEmail() != null && !request.getEmail().isEmpty()
                && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmailAndIdNot(request.getEmail(), userId)) {
                throw new GameException("Email already in use");
            }
            user.setEmail(request.getEmail());
        }

        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            String validationError = passwordValidator.validate(request.getPassword());
            if (validationError != null) {
                throw new GameException(validationError);
            }
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getImgUrl() != null) {
            user.setImgUrl(request.getImgUrl());
        }

        return userRepository.updateUser(user);
    }

}
