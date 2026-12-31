package com.BumerakStore.Backend;

import com.BumerakStore.Backend.security.CustomUserDetailsService;
import com.BumerakStore.Backend.service.PasswordRecovery;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PasswordRecoveryTest {
    @Autowired JdbcClient db;
    @Autowired PasswordEncoder encoder;
    @Autowired PasswordRecovery recovery;
    @Autowired CustomUserDetailsService details;
    @Autowired EntityManager em;
    final String email = UUID.randomUUID() + "@demo.invalid";
    final String original = "Original-only-test";
    final String next = "Different-only-test";

    long account(String role, boolean enabled) {
        return db.sql("INSERT INTO users(email,password,nombre,rol,enabled) VALUES (?,?,'Test',?,?) RETURNING id")
                .param(email).param(encoder.encode(original)).param(role).param(enabled).query(Long.class).single();
    }

    @Test @WithMockUser(roles="ADMIN")
    void adminCannotIssue() {
        long id = account("USER", true);
        assertThrows(AccessDeniedException.class, () -> recovery.issue(id));
    }

    @Test @WithMockUser(roles="SUPERADMIN")
    void cannotResetOwner() {
        assertNull(recovery.issue(account("SUPERADMIN", true)));
    }

    @Test @WithMockUser(roles="SUPERADMIN")
    void cannotResetDisabledAccount() {
        assertNull(recovery.issue(account("USER", false)));
    }

    @Test @WithMockUser(roles="SUPERADMIN")
    void expired() {
        long id = account("ADMIN", true);
        String code = recovery.issue(id);
        assertNotNull(code);
        db.sql("UPDATE users SET recovery_until=now() - interval '1 minute' WHERE id=?").param(id).update();
        assertFalse(recovery.redeem(email, code, next));
    }

    @Test @WithMockUser(roles="SUPERADMIN")
    void replaceConsumeOnceAndRevokeOldSessions() {
        long id = account("TIENDA", true);
        String first = recovery.issue(id);
        String code = recovery.issue(id);
        assertNotEquals(first, code);
        assertNotEquals(code, db.sql("SELECT recovery_digest FROM users WHERE id=?").param(id).query(String.class).single());
        assertTrue(encoder.matches(original, details.loadAtVersion(email, 0).getPassword()));
        assertFalse(recovery.redeem(email, first, next));
        assertFalse(recovery.redeem("other@demo.invalid", code, next));
        assertFalse(recovery.redeem(email, code, original));
        assertFalse(recovery.redeem(email, code, code));
        assertTrue(recovery.redeem(email, code, next));
        em.clear();
        assertFalse(recovery.redeem(email, code, original));
        assertThrows(UsernameNotFoundException.class, () -> details.loadAtVersion(email, 0));
        assertTrue(encoder.matches(next, details.loadAtVersion(email, 1).getPassword()));
        assertEquals("TIENDA", db.sql("SELECT rol FROM users WHERE id=?").param(id).query(String.class).single());
    }
}
