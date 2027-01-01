package com.BumerakStore.Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StoreSettingsRequest(
        @NotNull @Valid StoreRequest store,
        @Size(max = 100) String bankName,
        @Size(max = 150) String accountHolder,
        @Pattern(regexp = "[0-9]{6,24}|", message = "La cuenta debe tener entre 6 y 24 dígitos")
        String accountNumber,
        @Pattern(regexp = "(?:[+]51)?9[0-9]{8}|", message = "Ingresa un celular peruano de 9 dígitos para Yape")
        String yapeNumber,
        Boolean showBankToBuyer,
        Boolean showYapeToBuyer,
        @Size(max = 500) String coverUrl,
        @Size(max = 80) String seoTitle,
        @Size(max = 180) String seoDescription
) {
    public StoreSettingsRequest(StoreRequest store, String bankName, String accountHolder, String accountNumber,
                                String yapeNumber, Boolean bank, Boolean yape) {
        this(store, bankName, accountHolder, accountNumber, yapeNumber, bank, yape, null, null, null);
    }

    // Older clients omit these flags. Sharing payment details requires explicit consent.
    public StoreSettingsRequest {
        showBankToBuyer = Boolean.TRUE.equals(showBankToBuyer);
        showYapeToBuyer = Boolean.TRUE.equals(showYapeToBuyer);
    }

    public StoreSettingsRequest(StoreRequest store, String bankName, String accountHolder,
                                 String accountNumber, String yapeNumber) {
        this(store, bankName, accountHolder, accountNumber, yapeNumber, false, false);
    }
}
