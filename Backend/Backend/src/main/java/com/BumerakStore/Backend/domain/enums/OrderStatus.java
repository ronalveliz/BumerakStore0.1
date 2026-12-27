package com.BumerakStore.Backend.domain.enums;

/**
 * Ciclo de vida de un pedido.
 */
public enum OrderStatus {
    PENDING,   // Creado, pendiente de pago
    PAID,      // Pagado
    PREPARING,
    SHIPPED,   // Enviado
    COMPLETED, // Entregado
    CANCELLED  // Cancelado
}
