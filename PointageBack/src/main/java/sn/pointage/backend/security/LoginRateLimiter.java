package sn.pointage.backend.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitation de debit en memoire par adresse IP pour proteger /api/users/login
 * contre les attaques par force brute. En cluster, remplacer par Redis / Bucket4j.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_SECONDS = 60L;

    private final ConcurrentHashMap<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    public boolean allowAttempt(String key) {
        String safeKey = (key == null || key.isBlank()) ? "unknown" : key;
        long now = Instant.now().getEpochSecond();
        long cutoff = now - WINDOW_SECONDS;

        Deque<Long> timestamps = attempts.computeIfAbsent(safeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_ATTEMPTS) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }

    public void reset(String key) {
        if (key != null) {
            attempts.remove(key);
        }
    }
}
