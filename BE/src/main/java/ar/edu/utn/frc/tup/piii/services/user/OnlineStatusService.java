package ar.edu.utn.frc.tup.piii.services.user;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OnlineStatusService {

    private static final long ONLINE_THRESHOLD_SECONDS = 180;

    private final ConcurrentHashMap<String, Instant> lastSeen = new ConcurrentHashMap<>();

    public void markOnline(String userId) {
        lastSeen.put(userId, Instant.now());
    }

    public boolean isOnline(String userId) {
        Instant last = lastSeen.get(userId);
        if (last == null) return false;
        return last.isAfter(Instant.now().minusSeconds(ONLINE_THRESHOLD_SECONDS));
    }
}
