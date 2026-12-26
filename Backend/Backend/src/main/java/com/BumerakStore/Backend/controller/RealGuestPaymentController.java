package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.GuestCheckoutRequest;
import com.BumerakStore.Backend.dto.request.RealGuestPaymentRequest;
import com.BumerakStore.Backend.service.DlocalGateway;
import com.BumerakStore.Backend.service.RealGuestPayments;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequiredArgsConstructor
public class RealGuestPaymentController {
    private final RealGuestPayments payments;
    private final DlocalGateway gateway;
    private final JsonMapper mapper;

    @GetMapping("/api/checkout/config")
    public Map<String, String> configuration() {
        return Map.of("mode", gateway.mode());
    }

    @PostMapping("/api/orders/guest/real-payment")
    public ResponseEntity<RealGuestPayments.State> start(@Valid @RequestBody RealGuestPaymentRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(payments.start(request));
    }

    @PostMapping("/api/orders/guest/real-payment/status")
    public ResponseEntity<RealGuestPayments.State> status(@Valid @RequestBody GuestCheckoutRequest.Payment request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(payments.status(request.token()));
    }

    @PostMapping("/api/webhooks/dlocal")
    public void webhook(@RequestHeader(value = "Authorization", required = false) String signature,
                        @RequestHeader(value = "X-Date", required = false) String date,
                        @RequestBody byte[] body) {
        String payload = new String(body, StandardCharsets.UTF_8);
        gateway.verifyWebhook(date, payload, signature);
        payments.webhook(mapper.readTree(payload));
    }
}
