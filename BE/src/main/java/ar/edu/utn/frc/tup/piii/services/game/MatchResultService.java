package ar.edu.utn.frc.tup.piii.services.game;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.edu.utn.frc.tup.piii.domains.entities.MatchResultEntity;
import ar.edu.utn.frc.tup.piii.domains.model.MatchResult;
import ar.edu.utn.frc.tup.piii.dtos.common.MatchResultDTO;
import ar.edu.utn.frc.tup.piii.repositories.jpa.MatchResultRepository;
import ar.edu.utn.frc.tup.piii.utils.mapper.GenericMapper;

@Service
public class MatchResultService {

    private final MatchResultRepository matchResultRepository;
    private final GenericMapper genericMapper;

    public MatchResultService(
            MatchResultRepository matchResultRepository,
            GenericMapper genericMapper) {

        this.matchResultRepository = matchResultRepository;
        this.genericMapper = genericMapper;
    }

    @Transactional(readOnly = true)
    public List<MatchResultDTO> getMatchResultsByGameId(String gameId) {
        MatchResultEntity entity = matchResultRepository.findByGameId(gameId);
        return entity == null ? List.of() : List.of(genericMapper.map(entity, MatchResultDTO.class));
    }

    @Transactional(readOnly = true)
    public List<MatchResultDTO> getMatchResultsByWinnerId(String winnerId) {

        return genericMapper.mapList(
                matchResultRepository.findByWinnerId(winnerId),
                MatchResultDTO.class);
    }

    @Transactional(readOnly = true)
    public List<MatchResultDTO> getMatchResultsByLoserId(String loserId) {

        return genericMapper.mapList(
                matchResultRepository.findByLoserId(loserId),
                MatchResultDTO.class);
    }

    @Transactional(readOnly = true)
    public MatchResultDTO getMatchResultById(Long id) {

        return matchResultRepository.findById(id)
                .map(entity -> genericMapper.map(entity, MatchResultDTO.class))
                .orElse(null);
    }

    @Transactional
    public MatchResultDTO createMatchResult(MatchResultDTO dto) {

        MatchResult model = genericMapper.map(dto, MatchResult.class);

        if (model.getPlayedAt() == null) {
            model.setPlayedAt(Instant.now());
        }

        MatchResultEntity entity =
                genericMapper.map(model, MatchResultEntity.class);

        MatchResultEntity saved =
                matchResultRepository.save(entity);

        return genericMapper.map(saved, MatchResultDTO.class);
    }
}