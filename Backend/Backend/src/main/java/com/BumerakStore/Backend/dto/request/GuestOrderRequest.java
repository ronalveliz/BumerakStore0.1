package com.BumerakStore.Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record GuestOrderRequest(
        @Email @NotBlank String guestEmail,
        @NotNull Long storeId,
        @NotBlank @Pattern(regexp = "[A-Z]{2}") String destinationCountryCode,
        @NotEmpty List<@NotNull @Valid GuestOrderItem> items
) {
    public record GuestOrderItem(
            @NotNull Long productId,
            @NotNull @Positive Integer cantidad
    ) {}
}
