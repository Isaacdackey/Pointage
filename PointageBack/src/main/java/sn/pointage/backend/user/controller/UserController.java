package sn.pointage.backend.user.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import sn.pointage.backend.security.AuthenticatedUser;
import sn.pointage.backend.security.LoginRateLimiter;
import sn.pointage.backend.shared.exception.TooManyRequestsException;
import sn.pointage.backend.shared.response.RestResponse;
import sn.pointage.backend.user.dto.AuthResponse;
import sn.pointage.backend.user.dto.ChangePasswordRequest;
import sn.pointage.backend.user.dto.CreateUserRequest;
import sn.pointage.backend.user.dto.LoginRequest;
import sn.pointage.backend.user.dto.UserResponse;
import sn.pointage.backend.user.service.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final LoginRateLimiter loginRateLimiter;

    @PostMapping("/login")
    public ResponseEntity<RestResponse<AuthResponse>> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        if (!loginRateLimiter.allowAttempt(clientIp)) {
            throw new TooManyRequestsException("Trop de tentatives de connexion. Veuillez patienter une minute.");
        }
        AuthResponse response = userService.login(request);
        loginRateLimiter.reset(clientIp);
        return ResponseEntity.ok(RestResponse.success(response, "Connexion réussie"));
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RestResponse<List<UserResponse>>> getAllUsers() {
        List<UserResponse> users = userService.getAllUsers();
        return ResponseEntity.ok(RestResponse.success(users, "Liste des utilisateurs récupérée avec succès"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RestResponse<UserResponse>> getUserById(
        @PathVariable Long id,
        @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        UserResponse response = userService.getUserById(id, actor);
        return ResponseEntity.ok(RestResponse.success(response, "Utilisateur trouvé"));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<RestResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(RestResponse.success(response, HttpStatus.CREATED));
    }

    @PatchMapping("/{id}/change-password")
    public ResponseEntity<RestResponse<Void>> changePassword(
        @PathVariable Long id,
        @Valid @RequestBody ChangePasswordRequest request,
        @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        userService.changePassword(id, request, actor);
        return ResponseEntity.ok(RestResponse.success(null, "Mot de passe modifié avec succès"));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
