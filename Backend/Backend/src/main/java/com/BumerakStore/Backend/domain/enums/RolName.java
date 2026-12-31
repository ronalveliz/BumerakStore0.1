package com.BumerakStore.Backend.domain.enums;

/**
 * Define los roles globales de los usuarios en el sistema.
 * Se usan para autorización a nivel de endpoints con Spring Security.
 */
public enum RolName {
    SUPERADMIN, // Solo se asigna desde la base de datos
    ADMIN,    // Gestión del marketplace
    TIENDA,   // Dueño de tienda(s)
    EMPLEADO, // Trabaja en una o varias tiendas
    USER;     // Cliente registrado

    public boolean administrator() {
        return this == ADMIN || this == SUPERADMIN;
    }

    public boolean canManage(RolName target) {
        return target != null && target != SUPERADMIN
                && (this == SUPERADMIN || (this == ADMIN && target != ADMIN));
    }

    public boolean canAssign(RolName target, RolName next) {
        return canManage(target) && canManage(next);
    }
}
