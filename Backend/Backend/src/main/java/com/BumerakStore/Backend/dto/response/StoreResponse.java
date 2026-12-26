package com.BumerakStore.Backend.dto.response;

public record StoreResponse(
        Long id,
        String name,
        String description,
        String imageUrl,
        Long ownerId,
        String status,
        String countryCode,
        String currencyCode,
        String whatsappNumber
) {}
