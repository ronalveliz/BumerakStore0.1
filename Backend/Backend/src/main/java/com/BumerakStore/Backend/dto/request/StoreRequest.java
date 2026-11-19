package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para solicitar la creación de una nueva tienda.
 */
public record StoreRequest(
        @NotBlank(message = "El nombre de la tienda es obligatorio") @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @Size(max = 500) String imageUrl,
        @jakarta.validation.constraints.Pattern(regexp = "^$|^[+]?[1-9][0-9]{7,14}$",
                message = "Usa el prefijo internacional y entre 8 y 15 digitos, sin espacios")
        String whatsappNumber
) {}
