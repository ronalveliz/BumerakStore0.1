package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordRecovery {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcClient db;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    private String digest(String value) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @PreAuthorize("hasRole('SUPERADMIN')")
    @Transactional
    public String issue(long id) {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        int changed = db.sql("""
                UPDATE users SET recovery_digest = ?, recovery_until = clock_timestamp() + interval '15 minutes'
                WHERE id = ? AND enabled AND rol <> 'SUPERADMIN'
                """).param(digest(code)).param(id).update();
        if (changed != 1) return null;
        log.info("recovery.issued userId={}", id);
        return code;
    }

    @Transactional
    public boolean redeem(String email, String code, String password) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{24}") || password == null
                || password.isBlank() || password.length() < 12 || password.equals(code)
                || password.getBytes(StandardCharsets.UTF_8).length > 72) return false;
        String hash = digest(code);
        var id = db.sql("""
                SELECT id FROM users WHERE lower(email) = lower(?) AND enabled AND rol <> 'SUPERADMIN'
                AND recovery_digest = ? AND recovery_until > clock_timestamp()
                """).param(email).param(hash).query(Long.class).optional();
        if (id.isEmpty()) return false;
        var user = users.findById(id.get()).orElseThrow();
        if (!user.isEnabled() || user.getRol() == RolName.SUPERADMIN
                || encoder.matches(password, user.getPassword())) return false;
        // Recheck at write time. Two simultaneous submissions can never both consume the code.
        int changed = db.sql("""
                UPDATE users SET password = ?, recovery_digest = NULL, recovery_until = NULL,
                    recovery_version = recovery_version + 1
                WHERE id = ? AND enabled AND rol <> 'SUPERADMIN' AND password = ?
                    AND recovery_digest = ? AND recovery_until > clock_timestamp()
                """).param(encoder.encode(password)).param(id.get()).param(user.getPassword()).param(hash).update();
        if (changed == 1) log.info("recovery.completed userId={}", id.get());
        return changed == 1;
    }
}
