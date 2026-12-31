package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.service.PasswordRecovery;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class RecoveryController {
    private final PasswordRecovery recovery;
    private final LoginLimits limits = new LoginLimits(System::currentTimeMillis);

    @PostMapping("/api/admin/users/{id}/temporary-password")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<?> issue(@PathVariable Long id) {
        String code = recovery.issue(id);
        if (code == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("code", code));
    }

    public record Reset(String email, String code, String newPassword) {
        @Override public String toString() { return "Reset[redacted]"; }
    }

    @PostMapping("/api/auth/recover")
    public ResponseEntity<Void> redeem(@RequestBody Reset input, HttpServletRequest http) {
        if (input.email() == null || input.email().isBlank() || input.email().length() > 255) {
            return ResponseEntity.badRequest().build();
        }
        var attempt = limits.begin(input.email(), http.getRemoteAddr());
        if (attempt.retrySeconds() > 0) {
            return ResponseEntity.status(429).header("Retry-After", Long.toString(attempt.retrySeconds())).build();
        }
        var result = LoginLimits.Result.UNAVAILABLE;
        try {
            boolean ok = recovery.redeem(input.email().strip(), input.code(), input.newPassword());
            result = ok ? LoginLimits.Result.SUCCESS : LoginLimits.Result.FAILURE;
            return ResponseEntity.status(ok ? 204 : 400).build();
        } finally {
            limits.finish(attempt, result);
        }
    }
}
