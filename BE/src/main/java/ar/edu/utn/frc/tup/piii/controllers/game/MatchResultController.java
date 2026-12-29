package ar.edu.utn.frc.tup.piii.controllers.game;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/match-results")
@RequiredArgsConstructor
public class MatchResultController {

    private final MatchResultRepository matchResultRepository;

    @GetMapping
    public ResponseEntity<List<MatchResultEntity>> getAll() {
        return ResponseEntity.ok(matchResultRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MatchResultEntity> getById(@PathVariable Long id) {
        return matchResultRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/winner/{winnerId}")
    public ResponseEntity<List<MatchResultEntity>> getByWinnerId(@PathVariable String winnerId) {
        return ResponseEntity.ok(matchResultRepository.findByWinnerId(winnerId));
    }

    @GetMapping("/loser/{loserId}")
    public ResponseEntity<List<MatchResultEntity>> getByLoserId(@PathVariable String loserId) {
        return ResponseEntity.ok(matchResultRepository.findByLoserId(loserId));
    }

    @GetMapping("/by-player/{playerId}")
    public ResponseEntity<List<Map<String, Object>>> getByPlayerId(@PathVariable String playerId) {
        List<MatchResultEntity> asWinner = matchResultRepository.findByWinnerId(playerId);
        List<MatchResultEntity> asLoser = matchResultRepository.findByLoserId(playerId);

        List<Map<String, Object>> entries = Stream.concat(
            asWinner.stream().map(m -> toEntry(m, "win", m.getLoserId())),
            asLoser.stream().map(m -> toEntry(m, "loss", m.getWinnerId()))
        ).collect(Collectors.toList());

        entries.sort((a, b) -> ((String) b.get("date")).compareTo((String) a.get("date")));

        return ResponseEntity.ok(entries);
    }

    private Map<String, Object> toEntry(MatchResultEntity m, String result, String opponentId) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("id", m.getId().toString());
        entry.put("result", result);
        entry.put("opponent", opponentId);
        entry.put("duration", formatDuration(m.getDurationSeconds()));
        entry.put("date", m.getPlayedAt() != null ? m.getPlayedAt().toString() : "");
        entry.put("rounds", 0);
        return entry;
    }

    private String formatDuration(long seconds) {
        long min = seconds / 60;
        long sec = seconds % 60;
        return String.format("%02d:%02d", min, sec);
    }

    @PostMapping
    public ResponseEntity<MatchResultEntity> create(@RequestBody MatchResultEntity matchResult) {
        return ResponseEntity.ok(matchResultRepository.save(matchResult));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!matchResultRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        matchResultRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
