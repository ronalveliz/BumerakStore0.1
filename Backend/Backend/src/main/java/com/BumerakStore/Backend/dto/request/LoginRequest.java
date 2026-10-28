package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Datos para iniciar sesión.
 */
public record LoginRequest(
        @Email @NotBlank String email,
        @NotBlank String password
) {}