package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Datos para crear un producto. Nota: El precio lo envía el dueño, pero el backend lo valida.
 */
public record ProductRequest(
        @NotBlank String name,
        String description,
        @NotNull @DecimalMin(value = "0.0", inclusive = true) BigDecimal precio,
        @NotNull @PositiveOrZero Integer stock,
        @NotNull Long storeId,
        Long categoryId,
        String imageUrl
) {}