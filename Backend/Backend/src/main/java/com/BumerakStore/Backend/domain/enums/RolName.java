package com.BumerakStore.Backend.domain.enums;

/**
 * Define los roles globales de los usuarios en el sistema.
 * Se usan para autorización a nivel de endpoints con Spring Security.
 */
public enum RolName {
    ADMIN,    // Control total del marketplace
    TIENDA,   // Dueño de tienda(s)
    EMPLEADO, // Trabaja en una o varias tiendas
    USER      // Cliente registrado
}
