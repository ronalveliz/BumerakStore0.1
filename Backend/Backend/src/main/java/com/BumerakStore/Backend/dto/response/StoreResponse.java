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
        String whatsappNumber,
        String slug, String coverUrl, String seoTitle, String seoDescription
) {
    public StoreResponse(Long id, String name, String description, String imageUrl, Long ownerId,
                         String status, String countryCode, String currencyCode, String whatsappNumber) {
        this(id, name, description, imageUrl, ownerId, status, countryCode, currencyCode, whatsappNumber,
             null, null, null, null);
    }
}
