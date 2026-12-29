package ar.edu.utn.frc.tup.piii.services.user;

import ar.edu.utn.frc.tup.piii.domains.entities.FriendshipEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.domains.enums.FriendshipStatus;
import ar.edu.utn.frc.tup.piii.dtos.common.FriendDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.FriendRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.FriendshipRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final MatchResultRepository matchResultRepository;
    private final OnlineStatusService onlineStatusService;

    public FriendshipService(FriendshipRepository friendshipRepository,
                             UserRepository userRepository,
                             MatchResultRepository matchResultRepository,
                             OnlineStatusService onlineStatusService) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.matchResultRepository = matchResultRepository;
        this.onlineStatusService = onlineStatusService;
    }

    public List<FriendDTO> getFriends(String userId) {
        return friendshipRepository.findAcceptedFriendships(userId).stream()
                .map(f -> {
                    String friendId = f.getRequesterId().equals(userId) ? f.getAddresseeId() : f.getRequesterId();
                    UserEntity friend = userRepository.findById(friendId)
                            .orElseThrow(() -> new GameException("Friend user not found"));
                    return toFriendDTO(f.getId(), friend);
                })
                .collect(Collectors.toList());
    }

    public List<FriendRequestDTO> getIncomingRequests(String userId) {
        return friendshipRepository.findByAddresseeIdAndStatus(userId, FriendshipStatus.PENDING).stream()
                .map(f -> {
                    UserEntity requester = userRepository.findById(f.getRequesterId())
                            .orElseThrow(() -> new GameException("User not found"));
                    FriendRequestDTO dto = new FriendRequestDTO();
                    dto.setRequestId(f.getId());
                    dto.setFromUserId(requester.getId());
                    dto.setFromUsername(requester.getUsername());
                    dto.setFromAvatarUrl(requester.getImgUrl() != null ? requester.getImgUrl() : "");
                    dto.setCreatedAt(f.getCreatedAt());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void sendRequest(String requesterId, String addresseeUsername) {
        UserEntity addressee = userRepository.findByUsername(addresseeUsername)
                .orElseThrow(() -> new GameException("User not found: " + addresseeUsername));

        if (addressee.getId().equals(requesterId)) {
            throw new GameException("Cannot send friend request to yourself");
        }

        friendshipRepository.findBetweenUsers(requesterId, addressee.getId()).ifPresent(f -> {
            throw new GameException("Friendship already exists or request already sent");
        });

        FriendshipEntity friendship = new FriendshipEntity();
        friendship.setRequesterId(requesterId);
        friendship.setAddresseeId(addressee.getId());
        friendship.setStatus(FriendshipStatus.PENDING);
        friendship.setCreatedAt(LocalDateTime.now());
        friendshipRepository.save(friendship);
    }

    @Transactional
    public void acceptRequest(String requestId, String currentUserId) {
        FriendshipEntity friendship = friendshipRepository.findById(requestId)
                .orElseThrow(() -> new GameException("Friend request not found"));

        if (!friendship.getAddresseeId().equals(currentUserId)) {
            throw new GameException("Not authorized to accept this request");
        }
        if (friendship.getStatus() != FriendshipStatus.PENDING) {
            throw new GameException("Request is not pending");
        }

        friendship.setStatus(FriendshipStatus.ACCEPTED);
        friendship.setUpdatedAt(LocalDateTime.now());
        friendshipRepository.save(friendship);
    }

    @Transactional
    public void declineRequest(String requestId, String currentUserId) {
        FriendshipEntity friendship = friendshipRepository.findById(requestId)
                .orElseThrow(() -> new GameException("Friend request not found"));

        if (!friendship.getAddresseeId().equals(currentUserId)) {
            throw new GameException("Not authorized to decline this request");
        }

        friendshipRepository.delete(friendship);
    }

    @Transactional
    public void removeFriend(String friendshipId, String currentUserId) {
        FriendshipEntity friendship = friendshipRepository.findById(friendshipId)
                .orElseThrow(() -> new GameException("Friendship not found"));

        if (!friendship.getRequesterId().equals(currentUserId) && !friendship.getAddresseeId().equals(currentUserId)) {
            throw new GameException("Not authorized to remove this friendship");
        }

        friendshipRepository.delete(friendship);
    }

    public Map<String, Object> getPublicProfile(String userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new GameException("User not found"));

        List<MatchResultEntity> asWinner = matchResultRepository.findByWinnerId(userId);
        List<MatchResultEntity> asLoser = matchResultRepository.findByLoserId(userId);
        int totalGames = asWinner.size() + asLoser.size();
        int wins = asWinner.size();
        int losses = asLoser.size();
        double winRate = totalGames > 0 ? Math.round((wins * 1000.0 / totalGames)) / 10.0 : 0;

        String rank;
        String rankIcon;
        if (totalGames == 0) { rank = "Unranked"; rankIcon = "⚪"; }
        else if (winRate >= 70) { rank = "Master"; rankIcon = "👑"; }
        else if (winRate >= 50) { rank = "Elite"; rankIcon = "⭐"; }
        else if (winRate >= 30) { rank = "Challenger"; rankIcon = "🔥"; }
        else { rank = "Beginner"; rankIcon = "🌱"; }

        return Map.of(
                "userId", user.getId(),
                "username", user.getUsername(),
                "avatarUrl", user.getImgUrl() != null ? user.getImgUrl() : "",
                "rank", rank,
                "rankIcon", rankIcon,
                "totalGames", totalGames,
                "wins", wins,
                "losses", losses,
                "winRate", winRate,
                "online", onlineStatusService.isOnline(userId)
        );
    }

    private FriendDTO toFriendDTO(String friendshipId, UserEntity friend) {
        List<MatchResultEntity> asWinner = matchResultRepository.findByWinnerId(friend.getId());
        List<MatchResultEntity> asLoser = matchResultRepository.findByLoserId(friend.getId());
        int totalGames = asWinner.size() + asLoser.size();
        int wins = asWinner.size();
        double winRate = totalGames > 0 ? (wins * 100.0 / totalGames) : 0;

        String rank;
        String rankIcon;
        if (totalGames == 0) { rank = "Unranked"; rankIcon = "⚪"; }
        else if (winRate >= 70) { rank = "Master"; rankIcon = "👑"; }
        else if (winRate >= 50) { rank = "Elite"; rankIcon = "⭐"; }
        else if (winRate >= 30) { rank = "Challenger"; rankIcon = "🔥"; }
        else { rank = "Beginner"; rankIcon = "🌱"; }

        return new FriendDTO(
                friendshipId,
                friend.getId(),
                friend.getUsername(),
                friend.getImgUrl() != null ? friend.getImgUrl() : "",
                rank,
                rankIcon,
                onlineStatusService.isOnline(friend.getId())
        );
    }
}
