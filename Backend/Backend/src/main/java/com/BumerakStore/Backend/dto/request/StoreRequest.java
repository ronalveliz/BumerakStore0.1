package com.BumerakStore.Backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.groups.Default;

/**
 * Datos para solicitar la creación de una nueva tienda.
 */
public record StoreRequest(
        @NotBlank(message = "El nombre de la tienda es obligatorio") @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @Size(max = 500) String imageUrl,
        @Pattern(regexp = "^$|^[+]?[1-9][0-9]{7,14}$",
                message = "Usa el prefijo internacional y entre 8 y 15 digitos, sin espacios")
        String whatsappNumber,
        @Email(message = "Introduce un correo válido para la tienda") @Size(max = 254)
        String contactEmail,
        @NotBlank(groups = Creation.class, message = "El país de la tienda es obligatorio")
        @Pattern(groups = Creation.class, regexp = "[A-Z]{2}", message = "Usa un código de país de dos letras mayúsculas")
        String countryCode,
        @NotBlank(groups = Creation.class, message = "La moneda de la tienda es obligatoria")
        @Pattern(groups = Creation.class, regexp = "[A-Z]{3}", message = "Usa un código de moneda de tres letras mayúsculas")
        String currencyCode
) {
    public interface Creation extends Default {}
}
