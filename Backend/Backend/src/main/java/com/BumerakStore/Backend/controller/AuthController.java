package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.LoginRequest;
import com.BumerakStore.Backend.dto.request.RegisterRequest;
import com.BumerakStore.Backend.dto.response.AuthResponse;
import com.BumerakStore.Backend.service.AuthService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador para el registro e inicio de sesión.
 * Estas rutas son públicas (no requieren Token).
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final LoginLimits limits = new LoginLimits(System::currentTimeMillis);

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        var attempt = limits.begin(request.email(), http.getRemoteAddr());
        if (attempt.retrySeconds() > 0) {
            log.debug("login.rate_limited");
            return ResponseEntity.status(429).header("Retry-After", Long.toString(attempt.retrySeconds()))
                    .body(Map.of("message", "Demasiados intentos. Inténtalo de nuevo más tarde."));
        }
        var result = LoginLimits.Result.UNAVAILABLE;
        try {
            var response = authService.login(request);
            result = LoginLimits.Result.SUCCESS;
            log.info("login.success");
            return ResponseEntity.ok(response);
        } catch (BadCredentialsException | AccountStatusException | UsernameNotFoundException ex) {
            result = LoginLimits.Result.FAILURE;
            log.warn("login.failure");
            throw new BadCredentialsException("Credenciales incorrectas.");
        } finally {
            limits.finish(attempt, result);
        }
    }
}
