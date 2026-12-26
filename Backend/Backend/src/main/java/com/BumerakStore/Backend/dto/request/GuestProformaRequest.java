package com.BumerakStore.Backend.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record GuestProformaRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 1, max = 30) List<@NotNull @Valid Item> items
) {
    public record Item(@NotNull @Positive Long productId, @NotNull @Positive Integer cantidad) {}
}
