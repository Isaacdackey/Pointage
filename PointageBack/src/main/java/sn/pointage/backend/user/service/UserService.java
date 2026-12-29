package sn.pointage.backend.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import sn.pointage.backend.audit.service.AuditLogService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.pointage.backend.security.AuthenticatedUser;
import sn.pointage.backend.security.JwtService;
import sn.pointage.backend.shared.exception.EntityExistException;
import sn.pointage.backend.shared.exception.EntityNotFoundException;
import sn.pointage.backend.user.dto.AuthResponse;
import sn.pointage.backend.user.dto.ChangePasswordRequest;
import sn.pointage.backend.user.dto.CreateUserRequest;
import sn.pointage.backend.user.dto.LoginRequest;
import sn.pointage.backend.user.dto.UserResponse;
import sn.pointage.backend.user.model.Role;
import sn.pointage.backend.user.model.User;
import sn.pointage.backend.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Autowired(required = false)
    private AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
            .map(UserResponse::fromEntity)
            .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id, AuthenticatedUser actor) {
        assertSelfOrAdmin(id, actor);
        User user = userRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Utilisateur introuvable"));
        return UserResponse.fromEntity(user);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EntityExistException("Un compte avec cette adresse email existe déjà");
        }

        User user = User.builder()
            .fullName(request.fullName().trim())
            .email(normalizedEmail)
            .password(passwordEncoder.encode(request.password()))
            .role(request.role() != null ? request.role() : Role.USER)
            .phone(request.phone() != null ? request.phone().trim() : null)
            .location(request.location() != null ? request.location().trim() : "Exploitation")
            .active(true)
            .build();

        UserResponse created = UserResponse.fromEntity(userRepository.save(user));
        if (auditLogService != null) {
            auditLogService.record("USER_CREATED", "Utilisateur " + created.email(), "Rôle: " + created.role());
        }
        return created;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
            .orElseThrow(() -> new BadCredentialsException("Identifiants incorrects (email ou mot de passe)"));

        if (!user.isActive()) {
            throw new IllegalStateException("Ce compte utilisateur a été désactivé par un administrateur");
        }

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Identifiants incorrects (email ou mot de passe)");
        }

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        String jwtToken = jwtService.generateToken(user);
        if (auditLogService != null) {
            auditLogService.record(user.getEmail(), user.getRole().name(), "USER_LOGIN", user.getEmail(), "Connexion réussie", null);
        }

        return new AuthResponse(
            jwtToken,
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            user.getRole(),
            user.getLocation()
        );
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, AuthenticatedUser actor) {
        assertSelfOrAdmin(userId, actor);

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Utilisateur introuvable"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Le mot de passe actuel est incorrect");
        }

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("La confirmation ne correspond pas au nouveau mot de passe");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record("PASSWORD_CHANGED", user.getEmail(), "Mot de passe mis à jour");
        }
    }

    private void assertSelfOrAdmin(Long targetUserId, AuthenticatedUser actor) {
        if (actor == null) {
            throw new AccessDeniedException("Authentification requise");
        }
        boolean isAdmin = actor.role() == Role.SUPER_ADMIN;
        boolean isSelf = actor.userId() != null && actor.userId().equals(targetUserId);
        if (!isAdmin && !isSelf) {
            throw new AccessDeniedException("Vous n'êtes pas autorisé à accéder ou modifier ce compte");
        }
    }
}
