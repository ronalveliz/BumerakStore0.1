package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StoreGmailRequest(@NotBlank @Size(max = 32) String appPassword) {
    @Override
    public String toString() {
        return "StoreGmailRequest[appPassword=<oculta>]";
    }
}
