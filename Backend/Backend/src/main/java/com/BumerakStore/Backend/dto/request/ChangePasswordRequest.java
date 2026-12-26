package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Introduce la contraseña actual.")
        String currentPassword,
        @NotBlank(message = "Introduce la nueva contraseña.")
        @Size(min = 12, message = "La nueva contraseña debe tener al menos 12 caracteres.")
        String newPassword
) {}
