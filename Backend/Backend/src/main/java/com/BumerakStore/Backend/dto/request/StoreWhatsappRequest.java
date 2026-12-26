package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.Pattern;

public record StoreWhatsappRequest(
        @Pattern(regexp = "^$|^[+]?[1-9][0-9]{7,14}$",
                message = "Usa el prefijo internacional y entre 8 y 15 digitos, sin espacios")
        String whatsappNumber
) {}
