package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.GuestOrderRequest;
import com.BumerakStore.Backend.dto.request.GuestCheckoutRequest;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import com.BumerakStore.Backend.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder() {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrderFromCart());
    }

    @PostMapping("/guest")
    public ResponseEntity<OrderResponse> createGuestOrder(@Valid @RequestBody GuestOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createGuestOrder(request));
    }

    @GetMapping("/my-orders")
    public ResponseEntity<List<OrderResponse>> getMyOrders() {
        return ResponseEntity.ok(orderService.getMyOrders());
    }

    @PostMapping("/guest/checkout")
    public OrderService.GuestCheckout checkout(@Valid @RequestBody GuestCheckoutRequest request) {
        return orderService.createGuestCheckout(request);
    }

    @PostMapping("/guest/pay")
    public OrderService.GuestCheckout payGuestCheckout(@Valid @RequestBody GuestCheckoutRequest.Payment request) {
        return orderService.payGuestCheckout(request.token());
    }


    // Para el pago normal
    @PutMapping("/{id}/pay")
    public ResponseEntity<?> payOrder(@PathVariable Long id) {
        orderService.markOrderAsPaid(id);
        return ResponseEntity.ok(java.util.Map.of("message", "Pago confirmado con éxito"));
    }

}
