package com.BumerakStore.Backend.config;

import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.repository.ShoppingCartRepository; // <-- IMPORTANTE
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ShoppingCartRepository cartRepository; // <-- AÑADIDO
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        String adminEmail = "admin@bumerak.com";

        if (!userRepository.existsByEmail(adminEmail)) {
            // 1. Crear el usuario
            User admin = User.builder()
                    .email(adminEmail)
                    .password(passwordEncoder.encode("admin123"))
                    .nombre("Super Administrador")
                    .rol(RolName.ADMIN)
                    .enabled(true)
                    .build();
            userRepository.save(admin);

            // 2. Crear su carrito vacío (¡NUEVO!)
            ShoppingCart cart = ShoppingCart.builder()
                    .user(admin)
                    .build();
            cartRepository.save(cart);

            System.out.println("✅ Usuario ADMIN y su carrito creados exitosamente.");
        }
    }
}