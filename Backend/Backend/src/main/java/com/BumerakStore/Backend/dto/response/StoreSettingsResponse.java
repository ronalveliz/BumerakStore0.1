package com.BumerakStore.Backend.dto.response;

public record StoreSettingsResponse(
        StoreResponse store,
        String contactEmail,
        String bankName,
        String accountHolder,
        String accountNumber,
        String yapeNumber,
        boolean showBankToBuyer,
        boolean showYapeToBuyer
) {
    public StoreSettingsResponse(StoreResponse store, String contactEmail, String bankName, String accountHolder,
                                 String accountNumber, String yapeNumber) {
        this(store, contactEmail, bankName, accountHolder, accountNumber, yapeNumber, false, false);
    }
}
