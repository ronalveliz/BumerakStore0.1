package com.BumerakStore.Backend.controller;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

// Single-instance limits. Only bookkeeping is synchronized, never authentication.
final class LoginLimits {
    private static final long WINDOW = 900_000L;
    private static final int CAPACITY = 20_000;
    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private final Map<String, ArrayDeque<Long>> sources = new LinkedHashMap<>();
    private final LongSupplier clock;

    LoginLimits(LongSupplier clock) {
        this.clock = clock;
    }

    private static final class Account {
        final ArrayDeque<Long> failures = new ArrayDeque<>();
        int pending;
        long blockedUntil;
    }

    record Attempt(String key, long retrySeconds) {}

    private static <T> void makeRoom(Map<String,T> map) {
        if (map.size() >= CAPACITY) map.remove(map.keySet().iterator().next());
    }

    private static Attempt deny(long millis) {
        return new Attempt(null, Math.max(1, (millis + 999) / 1000));
    }

    synchronized Attempt begin(String email, String source) {
        long now = clock.getAsLong();
        var times = sources.remove(source);
        if (times == null) times = new ArrayDeque<>();
        makeRoom(sources);
        sources.put(source, times);
        while (!times.isEmpty() && times.peek() <= now - 60_000) times.remove();
        if (times.size() >= 60) return deny(times.peek() + 60_000 - now);
        times.add(now);

        String key = email.strip().toLowerCase(Locale.ROOT);
        Account a = accounts.remove(key);
        if (a == null) a = new Account();
        makeRoom(accounts);
        accounts.put(key, a);
        if (a.blockedUntil > now) return deny(a.blockedUntil - now);
        while (!a.failures.isEmpty() && a.failures.peek() <= now - WINDOW) a.failures.remove();
        if (a.failures.size() + a.pending >= 5) return deny(1000);
        a.pending++;
        return new Attempt(key, 0);
    }

    enum Result { SUCCESS, FAILURE, UNAVAILABLE }

    synchronized void finish(Attempt attempt, Result result) {
        Account a = accounts.get(attempt.key());
        if (a == null || a.pending == 0) return;
        a.pending--;
        long now = clock.getAsLong();
        if (result == Result.SUCCESS) a.failures.clear();
        if (result == Result.FAILURE) {
            while (!a.failures.isEmpty() && a.failures.peek() <= now - WINDOW) a.failures.remove();
            a.failures.add(now);
            if (a.failures.size() >= 5) {
                a.blockedUntil = now + WINDOW;
                a.failures.clear();
            }
        }
        if (a.pending == 0 && a.failures.isEmpty() && a.blockedUntil <= now) accounts.remove(attempt.key());
    }
}
