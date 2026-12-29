package ar.edu.utn.frc.tup.piii.services.auth;

import ar.edu.utn.frc.tup.piii.dtos.common.LoginRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.RefreshTokenRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.RegisterRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;
import ar.edu.utn.frc.tup.piii.exceptions.AuthenticationException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.utils.auth.JwtTokenProvider;
import ar.edu.utn.frc.tup.piii.utils.auth.PasswordValidator;
import ar.edu.utn.frc.tup.piii.utils.mapper.UserMapper;
import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.RefreshTokenEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002, SPEC-AUTH-003
 * Service for authentication operations
 * Methods: register(), authenticate(), validateToken(), refreshToken()
 */
@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_DURATION_MINUTES = 15;

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final PasswordValidator passwordValidator;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       JwtTokenProvider jwtTokenProvider,
                       RefreshTokenService refreshTokenService,
                       PasswordValidator passwordValidator) {
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.passwordValidator = passwordValidator;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Transactional
    public ResponseEntity<Map<String, Object>> register(RegisterRequestDTO request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new AuthenticationException("Email already registered");
        }
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new AuthenticationException("Username already taken");
        }

        String passwordError = passwordValidator.validate(request.getPassword());
        if (passwordError != null) {
            throw new AuthenticationException(passwordError);
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());
        UserEntity userEntity = UserMapper.toEntity(request, passwordHash);
        userEntity = userRepository.save(userEntity);

        String accessToken = jwtTokenProvider.generateToken(userEntity.getId(), userEntity.getUsername(), userEntity.getRole().name());
        RefreshTokenEntity refreshToken = refreshTokenService.createRefreshToken(userEntity.getId());
        UserDTO userDTO = UserMapper.toDTO(userEntity);

        Map<String, Object> response = new HashMap<>();
        response.put("accessToken", accessToken);
        response.put("refreshToken", refreshToken.getToken());
        response.put("user", userDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Transactional
    public ResponseEntity<Map<String, Object>> authenticate(LoginRequestDTO request) {
        UserEntity userEntity = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));

        if (isAccountLocked(userEntity)) {
            throw new AuthenticationException("Account is temporarily locked due to too many failed attempts. Try again later.");
        }

        if (!passwordEncoder.matches(request.getPassword(), userEntity.getPasswordHash())) {
            handleFailedLogin(userEntity);
            throw new AuthenticationException("Invalid username or password");
        }

        handleSuccessfulLogin(userEntity);

        String accessToken = jwtTokenProvider.generateToken(userEntity.getId(), userEntity.getUsername(), userEntity.getRole().name());
        RefreshTokenEntity refreshToken = refreshTokenService.createRefreshToken(userEntity.getId());
        UserDTO userDTO = UserMapper.toDTO(userEntity);

        Map<String, Object> response = new HashMap<>();
        response.put("accessToken", accessToken);
        response.put("refreshToken", refreshToken.getToken());
        response.put("user", userDTO);

        return ResponseEntity.ok(response);
    }

    @Transactional
    public ResponseEntity<Map<String, Object>> refreshToken(RefreshTokenRequestDTO request) {
        if (request == null || request.getRefreshToken() == null) {
            throw new AuthenticationException("Refresh token is required");
        }

        RefreshTokenEntity refreshToken = refreshTokenService.verifyRefreshToken(request.getRefreshToken());
        String userId = refreshToken.getUserId();

        UserEntity userEntity = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User not found"));

        if (isAccountLocked(userEntity)) {
            throw new AuthenticationException("Account is temporarily locked");
        }

        refreshTokenService.revokeRefreshToken(request.getRefreshToken());

        String newAccessToken = jwtTokenProvider.generateToken(userEntity.getId(), userEntity.getUsername(), userEntity.getRole().name());
        RefreshTokenEntity newRefreshToken = refreshTokenService.createRefreshToken(userEntity.getId());
        UserDTO userDTO = UserMapper.toDTO(userEntity);

        Map<String, Object> response = new HashMap<>();
        response.put("accessToken", newAccessToken);
        response.put("refreshToken", newRefreshToken.getToken());
        response.put("user", userDTO);

        return ResponseEntity.ok(response);
    }

    public ResponseEntity<Map<String, Object>> validateToken(String token) {
        if (token == null) {
            throw new AuthenticationException("Token is required");
        }

        JwtTokenProvider.ValidationResult result = jwtTokenProvider.validateToken(token);
        if (!result.isValid()) {
            throw new AuthenticationException(result.getErrorMessage());
        }

        String userId = jwtTokenProvider.getUserIdFromToken(token);
        String username = jwtTokenProvider.getUsernameFromToken(token);

        if (!userRepository.existsById(userId)) {
            throw new AuthenticationException("User no longer exists");
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userId);
        response.put("username", username);

        return ResponseEntity.ok(response);
    }

    private boolean isAccountLocked(UserEntity userEntity) {
        if (userEntity.getLockedUntil() != null && userEntity.getLockedUntil().isAfter(LocalDateTime.now())) {
            return true;
        }
        return false;
    }

    private void handleFailedLogin(UserEntity userEntity) {
        int attempts = userEntity.getFailedLoginAttempts() + 1;
        userEntity.setFailedLoginAttempts(attempts);

        if (attempts >= MAX_FAILED_ATTEMPTS) {
            userEntity.setLockedUntil(LocalDateTime.now().plusMinutes(LOCKOUT_DURATION_MINUTES));
        }
    }

    private void handleSuccessfulLogin(UserEntity userEntity) {
        if (userEntity.getFailedLoginAttempts() > 0 || userEntity.getLockedUntil() != null) {
            userEntity.setFailedLoginAttempts(0);
            userEntity.setLockedUntil(null);
        }
    }
}
