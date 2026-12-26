package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.AddCartItemRequest;
import com.BumerakStore.Backend.dto.request.GuestProformaRequest;
import com.BumerakStore.Backend.dto.response.CartResponse;
import com.BumerakStore.Backend.service.CartService;
import com.BumerakStore.Backend.service.EmailService;
import com.BumerakStore.Backend.service.GuestProformaRateLimit;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final EmailService emailService;
    private final GuestProformaRateLimit guestProformaRateLimit;

    @PostMapping("/guest/proforma")
    public ResponseEntity<?> sendGuestProforma(@Valid @RequestBody GuestProformaRequest request,
                                              HttpServletRequest httpRequest) {
        if (!guestProformaRateLimit.allow(request.email(), httpRequest.getRemoteAddr())) {
            return ResponseEntity.status(429).header("Retry-After", "60")
                    .body(Map.of("message", "Espera un minuto antes de volver a solicitar una proforma."));
        }
        for (CartService.Proforma proforma : cartService.createGuestProformas(request)) {
            send(proforma);
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/proforma")
    public ResponseEntity<Void> sendProforma() {
        CartService.Proforma proforma = cartService.createProforma();
        send(proforma);
        return ResponseEntity.noContent().build();
    }

    private void send(CartService.Proforma proforma) {
        emailService.sendCartProforma(proforma.email(), proforma.storeId(), proforma.storeEmail(), proforma.pdf());
    }

    @GetMapping
    public ResponseEntity<CartResponse> getCart() {
        return ResponseEntity.ok(cartService.getCart());
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ResponseEntity.ok(cartService.addItem(request));
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<CartResponse> updateItemQuantity(
            @PathVariable Long productId,
            @RequestParam Integer cantidad) {
        return ResponseEntity.ok(cartService.updateItemQuantity(productId, cantidad));
    }

}
