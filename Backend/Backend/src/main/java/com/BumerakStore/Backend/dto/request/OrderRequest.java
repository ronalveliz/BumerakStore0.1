package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OrderRequest(
        @NotBlank @Pattern(regexp = "[A-Z]{2}") String destinationCountryCode
) {}
