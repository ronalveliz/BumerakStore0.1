package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.dto.request.RealGuestPaymentRequest;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.repository.OrderRepository;
import com.BumerakStore.Backend.repository.ProductRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class RealGuestPayments {
    public record State(String status, String redirectUrl) {}
    private record Payment(String checkoutHash, String reference, String providerId, String redirectUrl,
                           String status, BigDecimal amount) {
        State state() {
            return new State(status, "PENDING".equals(status) ? redirectUrl : null);
        }
    }

    private final JdbcClient db;
    private final OrderRepository orders;
    private final ProductRepository products;
    private final DlocalGateway gateway;

    @Transactional
    public State start(RealGuestPaymentRequest input) {
        gateway.assertConfigured();
        String hash = OrderService.checkoutHash(input.token());
        List<Order> batch = lockedOrders(hash);
        Payment previous = lockedPayment(hash);
        if (previous != null) return previous.state();
        if (batch.stream().anyMatch(order -> order.getStatus() != OrderStatus.PENDING
                || !gateway.supports(order.getDestinationCountryCode(), order.getCurrencyCode())
                || order.getCreatedAt().isBefore(LocalDateTime.now().minusDays(6)))) {
            throw new BusinessException("Esta compra no admite pagos en soles. Crea una compra nueva.");
        }

        Map<String, BigDecimal> beneficiaries = new TreeMap<>();
        for (Order order : batch) {
            if (order.getTotal().signum() <= 0) throw new BusinessException("El importe de cada tienda debe ser positivo");
            beneficiaries.merge(gateway.seller(order.getStore().getId()), order.getTotal(), BigDecimal::add);
        }
        BigDecimal total = beneficiaries.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean yape = input.method() == RealGuestPaymentRequest.Method.YP;
        Map<String, String> payer = new HashMap<>(Map.of("name", input.name().strip(),
                "email", batch.getFirst().getGuestEmail(), "document", input.document()));
        if (yape) {
            if (input.phone() == null || input.phone().isBlank()) {
                throw new BusinessException("Ingresa el celular asociado a tu Yape");
            }
            if (total.compareTo(BigDecimal.ONE) < 0 || total.compareTo(BigDecimal.valueOf(2000)) > 0) {
                throw new BusinessException("Yape admite importes de S/ 1 a S/ 2.000 por operación");
            }
            payer.put("phone", "51" + input.phone());
        }
        String reference = "bs-" + hash.substring(0, 39);
        Map<String, Object> request = new HashMap<>();
        request.put("amount", total);
        request.put("currency", batch.getFirst().getCurrencyCode());
        request.put("country", batch.getFirst().getDestinationCountryCode());
        request.put("payment_method_id", input.method().name());
        request.put("payment_method_flow", "REDIRECT");
        request.put("payer", payer);
        request.put("device", Map.of("type", "WEB"));
        request.put("order_id", reference);
        request.put("callback_url", gateway.callbackUrl());
        request.put("notification_url", gateway.webhookUrl());
        request.put("splits", beneficiaries.entrySet().stream()
                .map(entry -> Map.of("account_id", entry.getKey(), "amount", entry.getValue())).toList());

        JsonNode response = gateway.create(reference, request);
        String providerId = response == null ? "" : response.path("id").asText("");
        if (providerId.isBlank() || providerId.length() > 100) {
            throw new BusinessException("La pasarela no devolvió una referencia de pago");
        }
        verifyDetails(response, reference, total);
        String status = response.path("status").asText("");
        String redirect = "PENDING".equals(status) ? trustedRedirect(response.path("redirect_url").asText("")) : null;
        if (!List.of("PENDING", "PAID", "REJECTED", "CANCELLED").contains(status)) {
            throw new BusinessException("La pasarela devolvió un estado de pago desconocido");
        }
        db.sql("""
                INSERT INTO guest_real_payments (checkout_hash, reference, provider_id, redirect_url, status, amount)
                VALUES (:hash, :reference, :provider, :redirect, :status, :amount)
                """).param("hash", hash).param("reference", reference).param("provider", providerId)
                .param("redirect", redirect, java.sql.Types.VARCHAR).param("status", status).param("amount", total).update();
        applyStatus(batch, status);
        return new State(status, redirect);
    }

    public State status(String token) {
        Payment payment = payment(OrderService.checkoutHash(token));
        return payment == null ? new State("NOT_STARTED", null) : payment.state();
    }

    @Transactional
    public void webhook(JsonNode notification) {
        String reference = notification.path("order_id").asText("");
        Payment payment = db.sql("""
                SELECT checkout_hash, reference, provider_id, redirect_url, status, amount
                FROM guest_real_payments WHERE reference = ?
                """).param(reference).query(Payment.class).optional()
                .orElseThrow(() -> new ResourceNotFoundException("Referencia de pago no encontrada"));
        List<Order> batch = lockedOrders(payment.checkoutHash());
        payment = lockedPayment(payment.checkoutHash());
        if (!payment.providerId().equals(notification.path("id").asText(""))) {
            throw new BusinessException("Referencia de la pasarela incorrecta");
        }
        verifyDetails(notification, payment.reference(), payment.amount());
        if (!"PENDING".equals(payment.status())) return;
        String status = notification.path("status").asText("");
        if (List.of("PAID", "REJECTED", "CANCELLED").contains(status)) {
            applyStatus(batch, status);
            db.sql("UPDATE guest_real_payments SET status = ?, redirect_url = NULL WHERE checkout_hash = ?")
                    .params(status, payment.checkoutHash()).update();
        }
    }

    private void applyStatus(List<Order> batch, String status) {
        for (Order order : batch) {
            if ("PAID".equals(status)) {
                order.setStatus(OrderStatus.PAID);
            } else if ("REJECTED".equals(status) || "CANCELLED".equals(status)) {
                order.setStatus(OrderStatus.CANCELLED);
                for (var item : order.getItems()) {
                    products.restoreStock(item.getProduct().getId(), item.getCantidad());
                }
            }
        }
    }

    private List<Order> lockedOrders(String hash) {
        List<Order> batch = orders.findAllByGuestCheckoutHashOrderById(hash);
        if (batch.isEmpty()) throw new ResourceNotFoundException("Compra de invitado no encontrada");
        return batch;
    }

    private Payment payment(String hash) {
        return db.sql("""
                SELECT checkout_hash, reference, provider_id, redirect_url, status, amount
                FROM guest_real_payments WHERE checkout_hash = ?
                """).param(hash).query(Payment.class).optional().orElse(null);
    }

    private Payment lockedPayment(String hash) {
        return db.sql("""
                SELECT checkout_hash, reference, provider_id, redirect_url, status, amount
                FROM guest_real_payments WHERE checkout_hash = ? FOR UPDATE
                """).param(hash).query(Payment.class).optional().orElse(null);
    }

    private void verifyDetails(JsonNode event, String reference, BigDecimal total) {
        JsonNode amount = event.path("amount");
        if (!reference.equals(event.path("order_id").asText(""))
                || !gateway.supports(event.path("country").asText(""), event.path("currency").asText(""))
                || !amount.isNumber() || total.compareTo(amount.decimalValue()) != 0) {
            throw new BusinessException("El país, la moneda, el importe o la referencia del pago no coinciden");
        }
    }

    private String trustedRedirect(String redirect) {
        try {
            URI uri = URI.create(redirect);
            String host = uri.getHost();
            if ("https".equals(uri.getScheme()) && host != null && uri.getUserInfo() == null
                    && (host.equals("dlocal.com") || host.endsWith(".dlocal.com"))) return redirect;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("La pasarela devolvió un enlace de pago inválido");
        }
        throw new BusinessException("La pasarela devolvió un enlace de pago inválido");
    }
}
