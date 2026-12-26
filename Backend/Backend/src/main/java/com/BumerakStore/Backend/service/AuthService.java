package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.dto.request.ChangePasswordRequest;
import com.BumerakStore.Backend.dto.request.LoginRequest;
import com.BumerakStore.Backend.dto.request.RegisterRequest;
import com.BumerakStore.Backend.dto.response.AuthResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import com.BumerakStore.Backend.security.jwt.JwtService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio encargado de la autenticación y registro de usuarios.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final ShoppingCartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("La nueva contraseña debe ocupar como máximo 72 bytes.");
        }
        User user = userRepository.findByEmail(email).filter(User::isEnabled)
                .orElseThrow(() -> new ForbiddenException("La cuenta no está disponible."));
        String currentHash = user.getPassword();
        if (!passwordEncoder.matches(request.currentPassword(), currentHash)) {
            throw new BusinessException("La contraseña actual es incorrecta.");
        }
        if (passwordEncoder.matches(request.newPassword(), currentHash)) {
            throw new BusinessException("Elige una contraseña distinta de la actual.");
        }
        if (userRepository.updatePassword(user.getId(), currentHash, passwordEncoder.encode(request.newPassword())) != 1) {
            throw new BusinessException("No se pudo actualizar la contraseña. Vuelve a intentarlo.");
        }
    }

    /**
     * Registra un nuevo usuario en el sistema.
     * Le asigna el rol de USER por defecto y le crea un carrito de compras vacío.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // 1. Validar que el email no esté ya registrado
        if (userRepository.existsByEmail(request.email())) {
            throw new RuntimeException("El email ya está registrado");
        }

        // 2. Crear el usuario y encriptar su contraseña
        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .nombre(request.nombre())
                .rol(RolName.USER)
                .enabled(true)
                .build();
        userRepository.save(user);

        // 3. Crearle un carrito de compras automáticamente
        ShoppingCart cart = ShoppingCart.builder()
                .user(user)
                .build();
        cartRepository.save(cart);

        // 4. Generar y devolver el Token JWT
        String jwtToken = jwtService.generateToken(user.getEmail(), user.getRol().name());

        return new AuthResponse(jwtToken, user.getEmail(), user.getRol().name());
    }

    /**
     * Inicia sesión validando las credenciales con Spring Security.
     */
    public AuthResponse login(LoginRequest request) {
        // Esto valida automáticamente el email y la contraseña encriptada
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        // Si no lanzó excepción, las credenciales son correctas. Buscamos al usuario.
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // Generamos el Token JWT
        String jwtToken = jwtService.generateToken(user.getEmail(), user.getRol().name());

        return new AuthResponse(jwtToken, user.getEmail(), user.getRol().name());
    }
}
