package com.BumerakStore.Backend.domain.enums;

import org.junit.jupiter.api.Test;
import static com.BumerakStore.Backend.domain.enums.RolName.*;
import static org.junit.jupiter.api.Assertions.*;

class RolePermissionsTest {
    @Test
    void protectOwnersAndReserveAdministratorManagement() {
        for (RolName actor : RolName.values()) {
            assertFalse(actor.canManage(SUPERADMIN));
            for (RolName role : RolName.values()) {
                assertFalse(actor.canAssign(role, SUPERADMIN));
                assertFalse(actor.canAssign(SUPERADMIN, role));
            }
            assertEquals(actor == SUPERADMIN, actor.canManage(ADMIN));
            assertEquals(actor == SUPERADMIN, actor.canAssign(USER, ADMIN));
            assertEquals(actor == SUPERADMIN, actor.canAssign(ADMIN, USER));
        }
        assertTrue(ADMIN.canAssign(USER, TIENDA));
        assertTrue(SUPERADMIN.administrator());
        assertFalse(TIENDA.administrator());
    }
}
