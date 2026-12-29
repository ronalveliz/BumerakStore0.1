package com.BumerakStore.Backend;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RenderDatabaseTest {
    private static final String APP = "postgresql://app:a%40b+c%3Ad@db.example/test";
    private static final String OWNER = "postgres://owner:secret@db.example:5432/test";

    @Test
    void parsesSeparateRolesAndPreservesLegacyMode() {
        assertTrue(RenderDatabase.properties(null, null).isEmpty());
        var values = RenderDatabase.properties(APP, OWNER);
        assertEquals("a@b+c:d", values.get("DB_PASSWORD"));
        assertEquals("5432", values.get("DB_PORT"));
        assertEquals("owner", values.get("FLYWAY_USERNAME"));
        assertEquals("test", values.get("DB_NAME"));
    }

    @Test
    void rejectsUnsafeOrIncompletePairsWithoutLoggingCredentials() {
        for (String invalid : new String[]{null, APP, OWNER + "?sslmode=disable",
                OWNER + "2", OWNER.replace("db.example", "other.example"),
                OWNER.replace("5432", "5433"), OWNER + "%bad%"}) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> RenderDatabase.properties(APP, invalid));
            assertFalse(error.getMessage().contains("secret"));
            assertNull(error.getCause());
        }
    }
}
