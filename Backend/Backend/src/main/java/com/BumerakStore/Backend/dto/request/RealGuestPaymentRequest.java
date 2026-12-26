package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RealGuestPaymentRequest(
        @NotNull @Pattern(regexp = "[a-f0-9]{64}") String token,
        @NotNull Method method,
        @NotBlank @Size(max = 100) String name,
        @NotNull @Pattern(regexp = "[0-9]{8}|[0-9]{11}") String document,
        @Pattern(regexp = "9[0-9]{8}|") String phone
) {
    public enum Method { CARD, YP }
}
