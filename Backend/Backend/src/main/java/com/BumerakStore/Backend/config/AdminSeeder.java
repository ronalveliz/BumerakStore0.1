package com.BumerakStore.Backend.config;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea un usuario administrador por defecto si no existe en la base de datos.
 * Esto es útil para entornos de desarrollo y para el primer despliegue.
 */
@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        String adminEmail = "admin@bumerak.com";

        // Solo lo creamos si no existe en la base de datos
        if (!userRepository.existsByEmail(adminEmail)) {
            User admin = User.builder()
                    .email(adminEmail)
                    .password(passwordEncoder.encode("admin123")) // Se encripta automáticamente
                    .nombre("Super Administrador")
                    .rol(RolName.ADMIN)
                    .enabled(true)
                    .build();

            userRepository.save(admin);
            System.out.println("✅ Usuario ADMIN creado exitosamente: " + adminEmail);
        }
    }
}