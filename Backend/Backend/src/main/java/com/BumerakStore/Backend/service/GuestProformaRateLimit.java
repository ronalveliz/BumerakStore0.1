package com.BumerakStore.Backend.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class GuestProformaRateLimit {
    private record Attempt(Instant time, String email, String clientAddress) {}

    private final Clock clock = Clock.systemUTC();
    private final Deque<Attempt> attempts = new ArrayDeque<>();

    public synchronized boolean allow(String email, String clientAddress) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(Duration.ofMinutes(1));
        while (!attempts.isEmpty() && !attempts.getFirst().time().isAfter(cutoff)) {
            attempts.removeFirst();
        }
        String recipient = email.toLowerCase(Locale.ROOT);
        // Each guest request can send up to five store emails.
        if (attempts.size() >= 4 || attempts.stream().anyMatch(attempt -> attempt.email().equals(recipient))
                || attempts.stream().filter(attempt -> attempt.clientAddress().equals(clientAddress)).count() >= 2) {
            return false;
        }
        attempts.addLast(new Attempt(now, recipient, clientAddress));
        return true;
    }
}
