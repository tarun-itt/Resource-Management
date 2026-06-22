package com.prm.infrastructure.init;

import com.prm.infrastructure.persistence.jpa.UserSpringDataRepository;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * One-time startup runner that re-hashes the default admin password using the
 * application's own BCryptPasswordEncoder.
 *
 * Runs only when the "reset-admin" Spring profile is active:
 *   java -jar prm-server-1.0.0.jar --spring.profiles.active=reset-admin
 *
 * Remove or disable this class once the admin account is working.
 */
@Component
@Profile("reset-admin")
public class AdminPasswordResetRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminPasswordResetRunner.class);

    private final UserSpringDataRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminPasswordResetRunner(UserSpringDataRepository userRepository,
                                    PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        Optional<UserJpaEntity> adminOpt = userRepository.findByUsername("admin");
        if (adminOpt.isEmpty()) {
            log.warn("[ADMIN RESET] No user with username 'admin' found — skipping.");
            return;
        }

        UserJpaEntity admin = adminOpt.get();
        String newHash = passwordEncoder.encode("Admin@1234");
        admin.setPasswordHash(newHash);
        userRepository.save(admin);

        log.info("[ADMIN RESET] Admin password has been re-hashed successfully.");
        log.info("[ADMIN RESET] New hash: {}", newHash);
        log.info("[ADMIN RESET] You can now log in with: admin / Admin@1234");
    }
}
