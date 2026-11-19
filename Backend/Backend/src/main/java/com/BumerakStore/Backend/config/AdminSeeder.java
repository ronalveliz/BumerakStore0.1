package com.BumerakStore.Backend.config;

import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@ConditionalOnProperty(name = "app.admin.bootstrap-enabled", havingValue = "true")
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ShoppingCartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${ADMIN_BOOTSTRAP_EMAIL:}")
    private String email;

    @Value("${ADMIN_BOOTSTRAP_PASSWORD:}")
    private String password;

    @Override
    @Transactional
    public void run(String... args) {
        if (email.isBlank() || password.isBlank()) {
            if (environment.acceptsProfiles(Profiles.of("dev & !prod"))
                    && userRepository.existsByRolAndEnabledTrue(RolName.ADMIN)) {
                log.warn("Skipping incomplete local administrator bootstrap because an active administrator already exists");
                return;
            }
            throw new IllegalStateException("Set ADMIN_BOOTSTRAP_EMAIL and ADMIN_BOOTSTRAP_PASSWORD to enable administrator bootstrap");
        }

        String adminEmail = email.strip().toLowerCase(Locale.ROOT);
        if (!adminEmail.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                || password.length() < 16 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Invalid administrator bootstrap credentials");
        }

        var existing = userRepository.findByEmail(adminEmail);
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.getRol() != RolName.ADMIN || !user.isEnabled()
                    || !passwordEncoder.matches(password, user.getPassword())) {
                throw new IllegalStateException("The bootstrap email is already assigned to another account");
            }
            return;
        }

        User admin = userRepository.save(User.builder()
                .email(adminEmail)
                .password(passwordEncoder.encode(password))
                .nombre("Administrador")
                .rol(RolName.ADMIN)
                .enabled(true)
                .build());
        cartRepository.save(ShoppingCart.builder().user(admin).build());
    }
}
