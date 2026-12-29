package sn.pointage.backend.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import sn.pointage.backend.user.model.Role;
import sn.pointage.backend.user.model.User;
import sn.pointage.backend.user.repository.UserRepository;

/**
 * Cree automatiquement le premier compte SUPER_ADMIN au demarrage
 * uniquement si SEED_ADMIN_EMAIL et SEED_ADMIN_PASSWORD sont definis
 * et que le compte n'existe pas encore en base.
 */
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${SEED_ADMIN_EMAIL:}")
    private String seedAdminEmail;

    @Value("${SEED_ADMIN_PASSWORD:}")
    private String seedAdminPassword;

    @Value("${SEED_ADMIN_NAME:Amadou Diallo}")
    private String seedAdminName;

    @Override
    public void run(String... args) {
        if (seedAdminEmail == null || seedAdminEmail.isBlank()
            || seedAdminPassword == null || seedAdminPassword.isBlank()) {
            return;
        }

        String normalizedEmail = seedAdminEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("AdminSeeder : le compte {} existe deja, aucune creation.", normalizedEmail);
            return;
        }

        User admin = User.builder()
            .fullName(seedAdminName.trim())
            .email(normalizedEmail)
            .password(passwordEncoder.encode(seedAdminPassword))
            .role(Role.SUPER_ADMIN)
            .location("Direction Générale - Dakar")
            .active(true)
            .build();

        userRepository.save(admin);
        log.info("AdminSeeder : compte SUPER_ADMIN cree pour {}", normalizedEmail);
    }
}
