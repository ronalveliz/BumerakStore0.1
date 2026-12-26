package com.BumerakStore.Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;

public record GuestCheckoutRequest(
        @NotNull @Pattern(regexp = "[a-f0-9]{64}") String token,
        @NotEmpty List<@NotNull @Valid GuestOrderRequest> orders
) {
    public record Payment(@NotNull @Pattern(regexp = "[a-f0-9]{64}") String token) {}
}
