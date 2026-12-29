package ar.edu.utn.frc.tup.piii.repositories.jpa;

import ar.edu.utn.frc.tup.piii.domains.entities.FriendshipEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.FriendshipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendshipRepository extends JpaRepository<FriendshipEntity, String> {

    @Query("SELECT f FROM FriendshipEntity f WHERE f.status = 'ACCEPTED' AND (f.requesterId = :userId OR f.addresseeId = :userId)")
    List<FriendshipEntity> findAcceptedFriendships(@Param("userId") String userId);

    List<FriendshipEntity> findByAddresseeIdAndStatus(String addresseeId, FriendshipStatus status);

    @Query("SELECT f FROM FriendshipEntity f WHERE (f.requesterId = :u1 AND f.addresseeId = :u2) OR (f.requesterId = :u2 AND f.addresseeId = :u1)")
    Optional<FriendshipEntity> findBetweenUsers(@Param("u1") String u1, @Param("u2") String u2);
}
