package com.BumerakStore.Backend.domain.enums;

/**
 * Estado de una tienda en el marketplace.
 * Controla visibilidad y capacidad de operar.
 */
public enum StoreStatus {
    PENDING_APPROVAL, // Solicitada, esperando aprobación del admin
    ACTIVE,           // Aprobada y operando
    REJECTED,         // Rechazada por el admin
    SUSPENDED         // Suspendida por el admin
}
