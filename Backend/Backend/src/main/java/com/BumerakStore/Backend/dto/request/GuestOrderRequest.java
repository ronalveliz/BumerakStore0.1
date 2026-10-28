package com.BumerakStore.Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record GuestOrderRequest(
        @Email @NotBlank String guestEmail,
        @NotNull Long storeId,
        @NotEmpty List<@Valid GuestOrderItem> items
) {
    public record GuestOrderItem(
            @NotNull Long productId,
            @NotNull @Positive Integer cantidad
    ) {}
}