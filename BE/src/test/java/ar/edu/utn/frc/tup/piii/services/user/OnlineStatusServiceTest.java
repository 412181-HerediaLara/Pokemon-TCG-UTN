package ar.edu.utn.frc.tup.piii.services.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class OnlineStatusServiceTest {

    @InjectMocks
    private OnlineStatusService onlineStatusService;

    @Test
    void markOnline_should_makeUserOnline_when_calledOnce() {
        onlineStatusService.markOnline("user-1");

        assertTrue(onlineStatusService.isOnline("user-1"));
    }

    @Test
    void isOnline_should_returnFalse_when_userNeverMarked() {
        assertFalse(onlineStatusService.isOnline("never-seen-user"));
    }

    @Test
    void isOnline_should_returnTrue_when_recentlyMarked() {
        onlineStatusService.markOnline("user-1");

        assertTrue(onlineStatusService.isOnline("user-1"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void isOnline_should_returnFalse_when_lastSeenExceedsThreshold() {
        ConcurrentHashMap<String, Instant> lastSeen =
                (ConcurrentHashMap<String, Instant>) ReflectionTestUtils.getField(
                        onlineStatusService, "lastSeen");
        lastSeen.put("user-1", Instant.now().minusSeconds(200));

        assertFalse(onlineStatusService.isOnline("user-1"));
    }

    @Test
    void isOnline_should_returnFalse_when_differentUserQueried() {
        onlineStatusService.markOnline("user-1");

        assertFalse(onlineStatusService.isOnline("user-2"));
    }

    @Test
    void markOnline_should_trackMultipleUsersIndependently() {
        onlineStatusService.markOnline("user-1");
        onlineStatusService.markOnline("user-2");

        assertTrue(onlineStatusService.isOnline("user-1"));
        assertTrue(onlineStatusService.isOnline("user-2"));
        assertFalse(onlineStatusService.isOnline("user-3"));
    }

    @Test
    void markOnline_should_refreshTimestamp_when_calledAgain() {
        onlineStatusService.markOnline("user-1");
        onlineStatusService.markOnline("user-1");

        assertTrue(onlineStatusService.isOnline("user-1"));
    }
}
