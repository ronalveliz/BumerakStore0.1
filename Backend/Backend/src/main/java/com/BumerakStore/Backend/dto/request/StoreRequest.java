package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Datos para solicitar la creación de una nueva tienda.
 */
public record StoreRequest(
        @NotBlank(message = "El nombre de la tienda es obligatorio") String name,
        String description,
        String imageUrl
) {}