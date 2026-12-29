package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 *
 * Methods: findById(), findByUsername(), findByEmail(), findByActive(), save(), delete()
 */
@Repository
public interface UserRepository extends JpaRepository<UserEntity, String> {

    /**
     * Busca un usuario por su nombre de usuario (username)
     * @param username Nombre de usuario único
     * @return Optional con el usuario si existe
     */
    Optional<UserEntity> findByUsername(String username);

    /**
     * Busca un usuario por su correo electrónico
     * @param email Correo electrónico único del usuario
     * @return Optional con el usuario si existe
     */
    Optional<UserEntity> findByEmail(String email);

    /**
     * Busca todos los usuarios según su estado de activación
     * @param active true para usuarios activos, false para inactivos
     * @return Lista de usuarios con el estado especificado
     */
    List<UserEntity> findByActive(boolean active);

    /**
     * Busca un usuario por su ID
     * @param userId Identificador único del usuario
     * @return Optional con el usuario si existe
     */
    Optional<UserEntity> findById(String userId);

    boolean existsByUsernameAndIdNot(String username, String id);

    boolean existsByEmailAndIdNot(String email, String id);

    /**
     * Crea un nuevo usuario en la base de datos
     * @param user Entidad de usuario a crear
     * @return Usuario creado con ID generado
     */
    default UserEntity postUser(UserEntity user) {
        return save(user);
    }

    /**
     * Actualiza un usuario existente en la base de datos
     * @param user Entidad de usuario con los datos a actualizar
     * @return Usuario actualizado
     */
    default UserEntity updateUser(UserEntity user) {
        return save(user);
    }

    /**
     * Elimina un usuario de la base de datos por su ID
     * @param userId Identificador único del usuario a eliminar
     */
    default void deleteUser(String userId) {
        deleteById(userId);
    }

}
