package sn.pointage.backend.security;

import org.junit.jupiter.api.Test;
import sn.pointage.backend.user.model.Role;
import sn.pointage.backend.user.model.User;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long-geofleet-2026";

    @Test
    void shouldGenerateAndValidateJwtToken() {
        JwtService jwtService = new JwtService(SECRET, 2);
        User user = User.builder()
            .id(42L)
            .email("admin@geofleet.sn")
            .role(Role.SUPER_ADMIN)
            .build();

        String token = jwtService.generateToken(user);
        Optional<AuthenticatedUser> parsed = jwtService.parseAndValidate(token);

        assertTrue(parsed.isPresent());
        assertEquals(42L, parsed.get().userId());
        assertEquals("admin@geofleet.sn", parsed.get().email());
        assertEquals(Role.SUPER_ADMIN, parsed.get().role());
    }

    @Test
    void shouldRejectTamperedToken() {
        JwtService jwtService = new JwtService(SECRET, 2);
        User user = User.builder().id(1L).email("user@geofleet.sn").role(Role.USER).build();

        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 2) + "XX";

        assertTrue(jwtService.parseAndValidate(tampered).isEmpty());
    }

    @Test
    void shouldRejectTooShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 1));
    }

    @Test
    void shouldBlockExcessiveLoginAttempts() {
        LoginRateLimiter limiter = new LoginRateLimiter();
        for (int i = 0; i < 10; i++) {
            assertTrue(limiter.allowAttempt("127.0.0.1"));
        }
        assertFalse(limiter.allowAttempt("127.0.0.1"));
        limiter.reset("127.0.0.1");
        assertTrue(limiter.allowAttempt("127.0.0.1"));
    }
}
