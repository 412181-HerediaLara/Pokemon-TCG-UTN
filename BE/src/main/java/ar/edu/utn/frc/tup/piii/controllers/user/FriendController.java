package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.dtos.common.FriendDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.FriendRequestDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GameException;
import ar.edu.utn.frc.tup.piii.services.user.FriendshipService;
import ar.edu.utn.frc.tup.piii.services.user.OnlineStatusService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendshipService friendshipService;
    private final OnlineStatusService onlineStatusService;

    public FriendController(FriendshipService friendshipService, OnlineStatusService onlineStatusService) {
        this.friendshipService = friendshipService;
        this.onlineStatusService = onlineStatusService;
    }

    @GetMapping
    public ResponseEntity<List<FriendDTO>> getFriends(Authentication authentication) {
        String userId = authentication.getName();
        onlineStatusService.markOnline(userId);
        return ResponseEntity.ok(friendshipService.getFriends(userId));
    }

    @GetMapping("/requests")
    public ResponseEntity<List<FriendRequestDTO>> getIncomingRequests(Authentication authentication) {
        String userId = authentication.getName();
        return ResponseEntity.ok(friendshipService.getIncomingRequests(userId));
    }

    @PostMapping("/request")
    public ResponseEntity<Map<String, String>> sendRequest(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        String userId = authentication.getName();
        String username = body.get("username");
        if (username == null || username.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username is required"));
        }
        try {
            friendshipService.sendRequest(userId, username.trim());
            return ResponseEntity.ok(Map.of("message", "Friend request sent"));
        } catch (GameException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{requestId}/accept")
    public ResponseEntity<Map<String, String>> acceptRequest(
            @PathVariable String requestId,
            Authentication authentication) {
        try {
            friendshipService.acceptRequest(requestId, authentication.getName());
            return ResponseEntity.ok(Map.of("message", "Friend request accepted"));
        } catch (GameException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{requestId}/decline")
    public ResponseEntity<Map<String, String>> declineRequest(
            @PathVariable String requestId,
            Authentication authentication) {
        try {
            friendshipService.declineRequest(requestId, authentication.getName());
            return ResponseEntity.ok(Map.of("message", "Friend request declined"));
        } catch (GameException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{friendshipId}")
    public ResponseEntity<Map<String, String>> removeFriend(
            @PathVariable String friendshipId,
            Authentication authentication) {
        try {
            friendshipService.removeFriend(friendshipId, authentication.getName());
            return ResponseEntity.ok(Map.of("message", "Friend removed"));
        } catch (GameException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/users/{userId}/public-profile")
    public ResponseEntity<Map<String, Object>> getPublicProfile(
            @PathVariable String userId,
            Authentication authentication) {
        onlineStatusService.markOnline(authentication.getName());
        try {
            return ResponseEntity.ok(friendshipService.getPublicProfile(userId));
        } catch (GameException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
