package com.BumerakStore.Backend.controller;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class LoginLimitsTest {
    private final AtomicLong now = new AtomicLong();
    private final LoginLimits limits = new LoginLimits(now::get);

    private void failLogin() {
        var attempt = limits.begin("Demo@example.test", "ip");
        if (attempt.retrySeconds() != 0) throw new AssertionError();
        limits.finish(attempt, LoginLimits.Result.FAILURE);
    }

    @Test
    void lockExpiresWithoutExtension() {
        for (int i = 0; i < 5; i++) failLogin();
        if (limits.begin("demo@example.test", "other").retrySeconds() != 900) throw new AssertionError();
        now.set(899999);
        if (limits.begin("demo@example.test", "ip").retrySeconds() != 1) throw new AssertionError();
        now.incrementAndGet();
        failLogin();
    }

    @Test
    void successResetsAndServiceErrorsDoNotCount() {
        for (int i = 0; i < 4; i++) failLogin();
        limits.finish(limits.begin("demo@example.test", "ip"), LoginLimits.Result.UNAVAILABLE);
        limits.finish(limits.begin("demo@example.test", "ip"), LoginLimits.Result.SUCCESS);
        for (int i = 0; i < 5; i++) failLogin();
    }

    @Test
    void reservesConcurrentAttempts() {
        for (int i = 0; i < 5; i++) limits.begin("a", "ip");
        if (limits.begin("a", "ip").retrySeconds() == 0) throw new AssertionError();
        if (limits.begin("b", "ip").retrySeconds() != 0) throw new AssertionError();
    }

    @Test
    void limitsSourceAcrossAccounts() {
        for (int i = 0; i < 60; i++) limits.begin("user" + i, "ip");
        if (limits.begin("other", "ip").retrySeconds() != 60) throw new AssertionError();
        now.set(60000);
        if (limits.begin("other", "ip").retrySeconds() != 0) throw new AssertionError();
    }
}
