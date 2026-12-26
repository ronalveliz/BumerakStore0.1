package com.BumerakStore.Backend.dto.response;

public record StoreSettingsResponse(
        StoreResponse store,
        String contactEmail,
        String bankName,
        String accountHolder,
        String accountNumber,
        String yapeNumber
) {}
