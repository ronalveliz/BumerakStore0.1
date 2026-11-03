package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AddEmployeeRequest(
        @Email(message = "Debe ser un correo válido")
        @NotBlank(message = "El email es obligatorio")
        String email,

        @NotBlank(message = "El puesto es obligatorio")
        String position
) {}