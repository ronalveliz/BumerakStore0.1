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
        boolean showBankToBuyer,
        boolean showYapeToBuyer
) {
    public StoreSettingsRequest(StoreRequest store, String bankName, String accountHolder,
                                 String accountNumber, String yapeNumber) {
        this(store, bankName, accountHolder, accountNumber, yapeNumber, false, false);
    }
}
