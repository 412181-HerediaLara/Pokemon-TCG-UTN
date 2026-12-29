package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;
import ar.edu.utn.frc.tup.piii.services.user.OnlineStatusService;
import ar.edu.utn.frc.tup.piii.services.user.UserService;
import ar.edu.utn.frc.tup.piii.utils.mapper.UserMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002
 * REST Controller for user endpoints
 * Endpoints: POST /api/users, GET /api/users, GET /api/users/{id}, PUT /api/users/{id}, DELETE /api/users/{id}
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final OnlineStatusService onlineStatusService;

    public UserController(UserService userService, OnlineStatusService onlineStatusService) {
        this.userService = userService;
        this.onlineStatusService = onlineStatusService;
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<Void> heartbeat(Authentication authentication) {
        onlineStatusService.markOnline(authentication.getName());
        return ResponseEntity.ok().build();
    }


    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> createUser(@Valid @RequestBody UserDTO userDto) {
        UserEntity entity = UserMapper.toEntity(userDto);
        UserEntity created = userService.createUser(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserMapper.toDTO(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    public ResponseEntity<UserDTO> updateUser(@PathVariable String id, @Valid @RequestBody UserDTO userDto) {
        Optional<UserEntity> existing = userService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        UserEntity entity = UserMapper.toEntity(userDto);
        UserEntity updated = userService.updateUser(id, entity);
        return ResponseEntity.ok(UserMapper.toDTO(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable String id) {
        Optional<UserEntity> existing = userService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

}
