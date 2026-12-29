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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FriendshipServiceTest {

    @Mock
    private FriendshipRepository friendshipRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MatchResultRepository matchResultRepository;

    @Mock
    private OnlineStatusService onlineStatusService;

    @InjectMocks
    private FriendshipService friendshipService;

    private UserEntity user1;
    private UserEntity user2;
    private FriendshipEntity acceptedFriendship;

    @BeforeEach
    void setUp() {
        user1 = new UserEntity();
        user1.setId("user-1");
        user1.setUsername("userOne");
        user1.setImgUrl("http://img.com/1.png");

        user2 = new UserEntity();
        user2.setId("user-2");
        user2.setUsername("userTwo");
        user2.setImgUrl(null);

        acceptedFriendship = new FriendshipEntity();
        acceptedFriendship.setId("friendship-1");
        acceptedFriendship.setRequesterId("user-1");
        acceptedFriendship.setAddresseeId("user-2");
        acceptedFriendship.setStatus(FriendshipStatus.ACCEPTED);
        acceptedFriendship.setCreatedAt(LocalDateTime.now());
    }

    // ── getFriends ────────────────────────────────────────────────────────────

    @Test
    void getFriends_should_returnEmptyList_when_noAcceptedFriendships() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(Collections.emptyList());

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertTrue(result.isEmpty());
    }

    @Test
    void getFriends_should_resolveFriendId_when_currentUserIsRequester() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals(1, result.size());
        assertEquals("user-2", result.get(0).getUserId());
        assertEquals("friendship-1", result.get(0).getFriendshipId());
    }

    @Test
    void getFriends_should_resolveFriendId_when_currentUserIsAddressee() {
        when(friendshipRepository.findAcceptedFriendships("user-2"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-1")).thenReturn(true);

        List<FriendDTO> result = friendshipService.getFriends("user-2");

        assertEquals(1, result.size());
        assertEquals("user-1", result.get(0).getUserId());
        assertTrue(result.get(0).isOnline());
    }

    @Test
    void getFriends_should_throwGameException_when_friendUserNotFound() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.empty());

        assertThrows(GameException.class, () -> friendshipService.getFriends("user-1"));
    }

    @Test
    void getFriends_should_returnUnranked_when_friendHasNoGamesPlayed() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("Unranked", result.get(0).getRank());
    }

    @Test
    void getFriends_should_returnMasterRank_when_winRateAbove70() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(makeMatchList(8));
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(makeMatchList(2));
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("Master", result.get(0).getRank());
    }

    @Test
    void getFriends_should_returnEliteRank_when_winRateAbove50() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(makeMatchList(6));
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(makeMatchList(4));
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("Elite", result.get(0).getRank());
    }

    @Test
    void getFriends_should_returnChallengerRank_when_winRateAbove30() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(makeMatchList(4));
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(makeMatchList(6));
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("Challenger", result.get(0).getRank());
    }

    @Test
    void getFriends_should_returnBeginnerRank_when_winRateBelow30() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(makeMatchList(1));
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(makeMatchList(9));
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("Beginner", result.get(0).getRank());
    }

    @Test
    void getFriends_should_useEmptyStringForAvatarUrl_when_friendImgUrlNull() {
        when(friendshipRepository.findAcceptedFriendships("user-1"))
                .thenReturn(List.of(acceptedFriendship));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        List<FriendDTO> result = friendshipService.getFriends("user-1");

        assertEquals("", result.get(0).getAvatarUrl());
    }

    // ── getIncomingRequests ───────────────────────────────────────────────────

    @Test
    void getIncomingRequests_should_returnEmptyList_when_noPendingRequests() {
        when(friendshipRepository.findByAddresseeIdAndStatus("user-1", FriendshipStatus.PENDING))
                .thenReturn(Collections.emptyList());

        List<FriendRequestDTO> result = friendshipService.getIncomingRequests("user-1");

        assertTrue(result.isEmpty());
    }

    @Test
    void getIncomingRequests_should_mapToDTO_with_avatarUrl_when_imgUrlSet() {
        FriendshipEntity pending = buildPendingFriendship("req-1", "user-2", "user-1");
        when(friendshipRepository.findByAddresseeIdAndStatus("user-1", FriendshipStatus.PENDING))
                .thenReturn(List.of(pending));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user1));

        List<FriendRequestDTO> result = friendshipService.getIncomingRequests("user-1");

        assertEquals(1, result.size());
        assertEquals("req-1", result.get(0).getRequestId());
        assertFalse(result.get(0).getFromAvatarUrl().isEmpty());
        assertNotNull(result.get(0).getCreatedAt());
    }

    @Test
    void getIncomingRequests_should_useEmptyStringForAvatarUrl_when_imgUrlNull() {
        FriendshipEntity pending = buildPendingFriendship("req-1", "user-2", "user-1");
        when(friendshipRepository.findByAddresseeIdAndStatus("user-1", FriendshipStatus.PENDING))
                .thenReturn(List.of(pending));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));

        List<FriendRequestDTO> result = friendshipService.getIncomingRequests("user-1");

        assertEquals("", result.get(0).getFromAvatarUrl());
    }

    @Test
    void getIncomingRequests_should_throwGameException_when_requesterNotFound() {
        FriendshipEntity pending = buildPendingFriendship("req-1", "user-2", "user-1");
        when(friendshipRepository.findByAddresseeIdAndStatus("user-1", FriendshipStatus.PENDING))
                .thenReturn(List.of(pending));
        when(userRepository.findById("user-2")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.getIncomingRequests("user-1"));
    }

    // ── sendRequest ───────────────────────────────────────────────────────────

    @Test
    void sendRequest_should_throwGameException_when_addresseeUsernameNotFound() {
        when(userRepository.findByUsername("unknownUser")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.sendRequest("user-1", "unknownUser"));
    }

    @Test
    void sendRequest_should_throwGameException_when_senderEqualsAddressee() {
        when(userRepository.findByUsername("userOne")).thenReturn(Optional.of(user1));

        GameException ex = assertThrows(GameException.class,
                () -> friendshipService.sendRequest("user-1", "userOne"));
        assertEquals("Cannot send friend request to yourself", ex.getMessage());
    }

    @Test
    void sendRequest_should_throwGameException_when_friendshipAlreadyExists() {
        when(userRepository.findByUsername("userTwo")).thenReturn(Optional.of(user2));
        when(friendshipRepository.findBetweenUsers("user-1", "user-2"))
                .thenReturn(Optional.of(acceptedFriendship));

        assertThrows(GameException.class,
                () -> friendshipService.sendRequest("user-1", "userTwo"));
    }

    @Test
    void sendRequest_should_savePendingFriendship_when_valid() {
        when(userRepository.findByUsername("userTwo")).thenReturn(Optional.of(user2));
        when(friendshipRepository.findBetweenUsers("user-1", "user-2"))
                .thenReturn(Optional.empty());

        friendshipService.sendRequest("user-1", "userTwo");

        ArgumentCaptor<FriendshipEntity> captor = ArgumentCaptor.forClass(FriendshipEntity.class);
        verify(friendshipRepository).save(captor.capture());
        FriendshipEntity saved = captor.getValue();
        assertEquals("user-1", saved.getRequesterId());
        assertEquals("user-2", saved.getAddresseeId());
        assertEquals(FriendshipStatus.PENDING, saved.getStatus());
        assertNotNull(saved.getCreatedAt());
    }

    // ── acceptRequest ─────────────────────────────────────────────────────────

    @Test
    void acceptRequest_should_throwGameException_when_friendshipNotFound() {
        when(friendshipRepository.findById("req-1")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.acceptRequest("req-1", "user-2"));
    }

    @Test
    void acceptRequest_should_throwGameException_when_currentUserIsNotAddressee() {
        acceptedFriendship.setStatus(FriendshipStatus.PENDING);
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        assertThrows(GameException.class,
                () -> friendshipService.acceptRequest("friendship-1", "user-3"));
    }

    @Test
    void acceptRequest_should_throwGameException_when_requestAlreadyAccepted() {
        acceptedFriendship.setStatus(FriendshipStatus.ACCEPTED);
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        assertThrows(GameException.class,
                () -> friendshipService.acceptRequest("friendship-1", "user-2"));
    }

    @Test
    void acceptRequest_should_setAcceptedStatusAndUpdatedAt_when_valid() {
        acceptedFriendship.setStatus(FriendshipStatus.PENDING);
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        friendshipService.acceptRequest("friendship-1", "user-2");

        ArgumentCaptor<FriendshipEntity> captor = ArgumentCaptor.forClass(FriendshipEntity.class);
        verify(friendshipRepository).save(captor.capture());
        assertEquals(FriendshipStatus.ACCEPTED, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getUpdatedAt());
    }

    // ── declineRequest ────────────────────────────────────────────────────────

    @Test
    void declineRequest_should_throwGameException_when_friendshipNotFound() {
        when(friendshipRepository.findById("req-1")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.declineRequest("req-1", "user-2"));
    }

    @Test
    void declineRequest_should_throwGameException_when_currentUserIsNotAddressee() {
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        assertThrows(GameException.class,
                () -> friendshipService.declineRequest("friendship-1", "user-3"));
    }

    @Test
    void declineRequest_should_deleteFriendship_when_valid() {
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        friendshipService.declineRequest("friendship-1", "user-2");

        verify(friendshipRepository).delete(acceptedFriendship);
    }

    // ── removeFriend ──────────────────────────────────────────────────────────

    @Test
    void removeFriend_should_throwGameException_when_friendshipNotFound() {
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.removeFriend("friendship-1", "user-1"));
    }

    @Test
    void removeFriend_should_throwGameException_when_currentUserIsNeitherMember() {
        acceptedFriendship.setRequesterId("user-1");
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        assertThrows(GameException.class,
                () -> friendshipService.removeFriend("friendship-1", "user-3"));
    }

    @Test
    void removeFriend_should_deleteFriendship_when_currentUserIsRequester() {
        acceptedFriendship.setRequesterId("user-1");
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        friendshipService.removeFriend("friendship-1", "user-1");

        verify(friendshipRepository).delete(acceptedFriendship);
    }

    @Test
    void removeFriend_should_deleteFriendship_when_currentUserIsAddressee() {
        acceptedFriendship.setRequesterId("user-1");
        acceptedFriendship.setAddresseeId("user-2");
        when(friendshipRepository.findById("friendship-1")).thenReturn(Optional.of(acceptedFriendship));

        friendshipService.removeFriend("friendship-1", "user-2");

        verify(friendshipRepository).delete(acceptedFriendship);
    }

    // ── getPublicProfile ──────────────────────────────────────────────────────

    @Test
    void getPublicProfile_should_throwGameException_when_userNotFound() {
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        assertThrows(GameException.class,
                () -> friendshipService.getPublicProfile("user-1"));
    }

    @Test
    void getPublicProfile_should_returnUnrankedWithZeroStats_when_noGamesPlayed() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertEquals("Unranked", result.get("rank"));
        assertEquals(0, result.get("totalGames"));
        assertEquals(0, result.get("wins"));
        assertEquals(0, result.get("losses"));
        assertEquals(0.0, result.get("winRate"));
    }

    @Test
    void getPublicProfile_should_returnMasterRank_when_winRateAtOrAbove70() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(makeMatchList(7));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(makeMatchList(3));
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertEquals("Master", result.get("rank"));
        assertEquals(10, result.get("totalGames"));
        assertEquals(7, result.get("wins"));
    }

    @Test
    void getPublicProfile_should_returnEliteRank_when_winRateAtOrAbove50() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(makeMatchList(5));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(makeMatchList(5));
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertEquals("Elite", result.get("rank"));
    }

    @Test
    void getPublicProfile_should_returnChallengerRank_when_winRateAtOrAbove30() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(makeMatchList(3));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(makeMatchList(7));
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertEquals("Challenger", result.get("rank"));
    }

    @Test
    void getPublicProfile_should_returnBeginnerRank_when_winRateBelow30() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(makeMatchList(2));
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(makeMatchList(8));
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertEquals("Beginner", result.get("rank"));
    }

    @Test
    void getPublicProfile_should_returnOnlineTrue_when_userIsOnline() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-1")).thenReturn(true);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertTrue((Boolean) result.get("online"));
    }

    @Test
    void getPublicProfile_should_useEmptyStringForAvatarUrl_when_imgUrlNull() {
        when(userRepository.findById("user-2")).thenReturn(Optional.of(user2));
        when(matchResultRepository.findByWinnerId("user-2")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-2")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-2")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-2");

        assertEquals("", result.get("avatarUrl"));
        assertEquals("user-2", result.get("userId"));
    }

    @Test
    void getPublicProfile_should_includeAllRequiredMapKeys() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user1));
        when(matchResultRepository.findByWinnerId("user-1")).thenReturn(Collections.emptyList());
        when(matchResultRepository.findByLoserId("user-1")).thenReturn(Collections.emptyList());
        when(onlineStatusService.isOnline("user-1")).thenReturn(false);

        Map<String, Object> result = friendshipService.getPublicProfile("user-1");

        assertTrue(result.containsKey("userId"));
        assertTrue(result.containsKey("username"));
        assertTrue(result.containsKey("avatarUrl"));
        assertTrue(result.containsKey("rank"));
        assertTrue(result.containsKey("rankIcon"));
        assertTrue(result.containsKey("totalGames"));
        assertTrue(result.containsKey("wins"));
        assertTrue(result.containsKey("losses"));
        assertTrue(result.containsKey("winRate"));
        assertTrue(result.containsKey("online"));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private List<MatchResultEntity> makeMatchList(int count) {
        return Collections.nCopies(count, new MatchResultEntity());
    }

    private FriendshipEntity buildPendingFriendship(String id, String requesterId, String addresseeId) {
        FriendshipEntity f = new FriendshipEntity();
        f.setId(id);
        f.setRequesterId(requesterId);
        f.setAddresseeId(addresseeId);
        f.setStatus(FriendshipStatus.PENDING);
        f.setCreatedAt(LocalDateTime.now());
        return f;
    }
}
