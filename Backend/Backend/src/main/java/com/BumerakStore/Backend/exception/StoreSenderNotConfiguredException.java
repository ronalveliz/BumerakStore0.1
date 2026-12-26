package com.BumerakStore.Backend.exception;

import org.springframework.mail.MailPreparationException;

public class StoreSenderNotConfiguredException extends MailPreparationException {
    public StoreSenderNotConfiguredException() {
        super("El correo de la tienda todavía no está autorizado como remitente.");
    }
}
