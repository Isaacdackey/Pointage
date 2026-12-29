package sn.pointage.backend.user.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import sn.pointage.backend.security.AuthenticatedUser;
import sn.pointage.backend.security.JwtService;
import sn.pointage.backend.user.dto.AuthResponse;
import sn.pointage.backend.user.dto.ChangePasswordRequest;
import sn.pointage.backend.user.dto.LoginRequest;
import sn.pointage.backend.user.model.Role;
import sn.pointage.backend.user.model.User;
import sn.pointage.backend.user.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtService jwtService = new JwtService("unit-test-secret-key-at-least-32-bytes-long-geofleet-2026", 12);

    @Test
    void shouldReturnRealJwtOnValidLogin() {
        UserService service = new UserService(userRepository, passwordEncoder, jwtService);
        User user = User.builder()
            .id(10L)
            .email("admin@geofleet.sn")
            .fullName("Amadou Diallo")
            .password(passwordEncoder.encode("Secret123!"))
            .role(Role.SUPER_ADMIN)
            .active(true)
            .build();

        when(userRepository.findByEmail("admin@geofleet.sn")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        AuthResponse res = service.login(new LoginRequest("admin@geofleet.sn", "Secret123!"));

        assertNotNull(res.token());
        assertEquals(3, res.token().split("\\.").length);
        assertTrue(jwtService.parseAndValidate(res.token()).isPresent());
    }

    @Test
    void shouldRejectInvalidPassword() {
        UserService service = new UserService(userRepository, passwordEncoder, jwtService);
        User user = User.builder()
            .id(10L)
            .email("admin@geofleet.sn")
            .password(passwordEncoder.encode("Secret123!"))
            .role(Role.SUPER_ADMIN)
            .active(true)
            .build();

        when(userRepository.findByEmail("admin@geofleet.sn")).thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class, () -> service.login(new LoginRequest("admin@geofleet.sn", "Wrong!")));
    }

    @Test
    void shouldBlockIdorOnChangePassword() {
        UserService service = new UserService(userRepository, passwordEncoder, jwtService);
        AuthenticatedUser actor = new AuthenticatedUser(2L, "user@geofleet.sn", Role.USER);

        assertThrows(AccessDeniedException.class, () -> service.changePassword(
            1L, new ChangePasswordRequest("old", "newPass1", "newPass1"), actor
        ));
    }
}
