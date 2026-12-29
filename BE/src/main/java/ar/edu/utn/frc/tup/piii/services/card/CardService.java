package ar.edu.utn.frc.tup.piii.services.card;

import ar.edu.utn.frc.tup.piii.dtos.common.CardDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface CardService {
    Page<CardDTO> getCardBySuperType(String superType, Pageable pageable);
    List<CardDTO> getAll();
    List<CardDTO> searchCards(String pokemonType, String effectType,
                           String rarity, String name);
    Page<CardDTO> getCardPaginated(Pageable pageable);
    long getCacheSize();
    boolean saveCard(CardDTO card);
    Optional<CardDTO> getCardById(String id);

    boolean isBasicEnergy(String cardId);

}
