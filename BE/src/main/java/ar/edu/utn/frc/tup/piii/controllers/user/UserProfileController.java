package ar.edu.utn.frc.tup.piii.controllers.user;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.entities.UserEntity;
import ar.edu.utn.frc.tup.piii.dtos.common.UpdateProfileRequestDTO;
import ar.edu.utn.frc.tup.piii.dtos.common.UserDTO;
import ar.edu.utn.frc.tup.piii.exceptions.AuthenticationException;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.repositories.jpa.UserRepository;
import ar.edu.utn.frc.tup.piii.services.user.UserService;
import ar.edu.utn.frc.tup.piii.utils.mapper.UserMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserRepository userRepository;
    private final MatchResultRepository matchResultRepository;
    private final UserService userService;

    public UserProfileController(UserRepository userRepository,
                                  MatchResultRepository matchResultRepository,
                                  UserService userService) {
        this.userRepository = userRepository;
        this.matchResultRepository = matchResultRepository;
        this.userService = userService;
    }

    @GetMapping("/me/profile")
    public ResponseEntity<Map<String, Object>> getProfile(Authentication authentication) {
        String userId = authentication.getName();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User not found"));

        List<MatchResultEntity> asWinner = matchResultRepository.findByWinnerId(userId);
        List<MatchResultEntity> asLoser = matchResultRepository.findByLoserId(userId);
        int totalGames = asWinner.size() + asLoser.size();
        int wins = asWinner.size();
        int losses = asLoser.size();
        double winRate = totalGames > 0 ? Math.round((wins * 1000.0 / totalGames)) / 10.0 : 0;

        String rank;
        String rankIcon;
        if (totalGames == 0) {
            rank = "Unranked";
            rankIcon = "⚪";
        } else if (winRate >= 70) {
            rank = "Master";
            rankIcon = "👑";
        } else if (winRate >= 50) {
            rank = "Elite";
            rankIcon = "⭐";
        } else if (winRate >= 30) {
            rank = "Challenger";
            rankIcon = "🔥";
        } else {
            rank = "Beginner";
            rankIcon = "🌱";
        }

        UserDTO userDTO = UserMapper.toDTO(user);

        Map<String, Object> profile = new HashMap<>();
        profile.put("username", userDTO.getUsername());
        profile.put("avatarUrl", userDTO.getImgUrl() != null ? userDTO.getImgUrl() : "");
        profile.put("rank", rank);
        profile.put("rankIcon", rankIcon);
        profile.put("totalGames", totalGames);
        profile.put("wins", wins);
        profile.put("losses", losses);
        profile.put("winRate", winRate);

        return ResponseEntity.ok(profile);
    }

    @PutMapping("/me/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @Valid @RequestBody UpdateProfileRequestDTO request,
            Authentication authentication) {
        String userId = authentication.getName();
        UserEntity updated = userService.updateProfile(userId, request);

        List<MatchResultEntity> asWinner = matchResultRepository.findByWinnerId(userId);
        List<MatchResultEntity> asLoser = matchResultRepository.findByLoserId(userId);
        int totalGames = asWinner.size() + asLoser.size();
        int wins = asWinner.size();
        int losses = asLoser.size();
        double winRate = totalGames > 0 ? Math.round((wins * 1000.0 / totalGames)) / 10.0 : 0;

        String rank;
        String rankIcon;
        if (totalGames == 0) {
            rank = "Unranked";
            rankIcon = "⚪";
        } else if (winRate >= 70) {
            rank = "Master";
            rankIcon = "👑";
        } else if (winRate >= 50) {
            rank = "Elite";
            rankIcon = "⭐";
        } else if (winRate >= 30) {
            rank = "Challenger";
            rankIcon = "🔥";
        } else {
            rank = "Beginner";
            rankIcon = "🌱";
        }

        UserDTO userDTO = UserMapper.toDTO(updated);

        Map<String, Object> profile = new HashMap<>();
        profile.put("username", userDTO.getUsername());
        profile.put("avatarUrl", userDTO.getImgUrl() != null ? userDTO.getImgUrl() : "");
        profile.put("rank", rank);
        profile.put("rankIcon", rankIcon);
        profile.put("totalGames", totalGames);
        profile.put("wins", wins);
        profile.put("losses", losses);
        profile.put("winRate", winRate);

        return ResponseEntity.ok(profile);
    }
}
