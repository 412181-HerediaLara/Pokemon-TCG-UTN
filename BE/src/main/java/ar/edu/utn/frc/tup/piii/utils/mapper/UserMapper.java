package ar.edu.utn.frc.tup.piii.utils.mapper;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.UserRole;
import ar.edu.utn.frc.tup.piii.domains.model.User;
import ar.edu.utn.frc.tup.piii.dtos.common.RegisterRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * SPEC-AUTH-001, SPEC-AUTH-002
 * Mapper for User entity <-> UserDTO conversions
 * Methods: toDTO(), toEntity(), toDTOList()
 */
public final class UserMapper {

    private UserMapper() {}

    public static UserDTO toDTO(User e) {
        if (e == null) {
            return null;
        }
        UserDTO dto = new UserDTO();
        dto.setUserId(e.getUserId());
        dto.setUsername(e.getUsername());
        dto.setImgUrl(e.getImgUrl());
        dto.setActive(e.isActive());
        dto.setCreationDate(e.getCreationDate());
        dto.setRole(e.getRole());
        return dto;
    }

    public static UserDTO toDTO(UserEntity e) {
        if (e == null) {
            return null;
        }
        UserDTO dto = new UserDTO();
        dto.setUserId(e.getId());
        dto.setUsername(e.getUsername());
        dto.setImgUrl(e.getImgUrl());
        dto.setActive(e.isActive());
        dto.setCreationDate(e.getCreationDate());
        dto.setRole(e.getRole());
        return dto;
    }

    public static UserEntity toEntity(UserDTO dto) {
        if (dto == null) {
            return null;
        }
        UserEntity e = new UserEntity();
        e.setId(dto.getUserId());
        e.setUsername(dto.getUsername());
        e.setImgUrl(dto.getImgUrl());
        e.setActive(dto.isActive());
        e.setCreationDate(dto.getCreationDate());
        e.setRole(dto.getRole() != null ? dto.getRole() : UserRole.PLAYER);
        e.setFailedLoginAttempts(0);
        e.setLockedUntil(null);
        return e;
    }

    public static UserEntity toEntity(User user) {
        if (user == null) {
            return null;
        }
        UserEntity e = new UserEntity();
        e.setId(user.getUserId());
        e.setUsername(user.getUsername());
        e.setPasswordHash(user.getPassword());
        e.setImgUrl(user.getImgUrl());
        e.setActive(user.isActive());
        e.setCreationDate(user.getCreationDate());
        e.setRole(user.getRole() != null ? user.getRole() : UserRole.PLAYER);
        e.setFailedLoginAttempts(user.getFailedLoginAttempts());
        e.setLockedUntil(user.getLockedUntil());
        return e;
    }

    public static List<UserDTO> toDTOList(List<UserEntity> entities) {
        List<UserDTO> list = new ArrayList<>();
        if (entities == null) {
            return list;
        }
        for (UserEntity e : entities) {
            list.add(toDTO(e));
        }
        return list;
    }

    public static User toEntity(RegisterRequestDTO request, String userId, String passwordHash) {
        if (request == null) {
            return null;
        }
        User user = new User();
        user.setUserId(userId);
        user.setUsername(request.getUsername());
        user.setPassword(passwordHash);
        user.setImgUrl(null);
        user.setActive(true);
        user.setCreationDate(new Date());
        user.setRole(UserRole.PLAYER);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        return user;
    }

    public static UserEntity toEntity(RegisterRequestDTO request, String passwordHash) {
        if (request == null) {
            return null;
        }
        UserEntity e = new UserEntity();
        e.setUsername(request.getUsername());
        e.setPasswordHash(passwordHash);
        e.setEmail(request.getEmail());
        e.setActive(true);
        e.setCreationDate(new Date());
        e.setRole(UserRole.PLAYER);
        e.setFailedLoginAttempts(0);
        return e;
    }
}
