package com.BumerakStore.Backend.dto.response;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String description,
        String imageUrl,
        BigDecimal precio,
        String currencyCode,
        Integer stock,
        boolean disponible,
        Long storeId,
        Long categoryId
) {}
