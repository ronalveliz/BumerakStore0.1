package com.BumerakStore.Backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.BumerakStore.Backend.security.jwt.JwtService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

@SpringBootTest(properties = {
        "DLOCAL_MODE=sandbox", "DLOCAL_LOGIN=fixture-login",
        "DLOCAL_TRANS_KEY=fixture-key", "DLOCAL_SECRET=fixture-secret",
        "DLOCAL_FRONTEND_ORIGIN=https://shop.example.test",
        "DLOCAL_BACKEND_ORIGIN=https://api.example.test",
        "app.cors.allowed-origins=https://shop.example.test"
})
@ActiveProfiles("secure-test")
@AutoConfigureMockMvc
class RealGuestPaymentsTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired JsonMapper mapper;
    @Autowired JwtService jwtService;

    @MockitoSpyBean DlocalGateway gateway;

    private final String email = UUID.randomUUID() + "@example.test";
    private final String token = UUID.randomUUID().toString().replace("-", "").repeat(2);
    private final String hash = OrderService.checkoutHash(token);

    @AfterEach
    void removeFixtures() {
        db.sql("DELETE FROM guest_real_payments WHERE checkout_hash = ?").param(hash).update();
        db.sql("DELETE FROM orders WHERE guest_checkout_hash = ?").param(hash).update();
        db.sql("DELETE FROM stores WHERE owner_id IN (SELECT id FROM users WHERE email = ?)").param(email).update();
        db.sql("DELETE FROM users WHERE email = ?").param(email).update();
    }

    @Test
    void blocksSwaggerAndLocalhostOutsideDevelopment() throws Exception {
        mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isForbidden());
        mvc.perform(get("/api/checkout/config").header("Origin", "http://localhost:4200"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/checkout/config").header("Origin", "https://shop.example.test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("sandbox"))
                .andExpect(jsonPath("$.currency").doesNotExist())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://shop.example.test"));
    }

    @Test
    void blocksBuyerConfirmationOutsideDevelopment() throws Exception {
        mvc.perform(put("/api/orders/1/pay").with(user("buyer@example.test").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsTokensIssuedBeforeAnAccountWasDisabled() throws Exception {
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'USER')")
                .param(email).update();
        String auth = "Bearer " + jwtService.generateToken(email, "USER");
        mvc.perform(get("/api/users/me").header("Authorization", auth)).andExpect(status().isOk());
        db.sql("UPDATE users SET enabled = FALSE WHERE email = ?").param(email).update();
        mvc.perform(get("/api/users/me").header("Authorization", auth)).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PAID", "REJECTED"})
    void chargesOneTotalAndProcessesMatchingNotificationsOnce(String finalStatus) throws Exception {
        String reference = "bs-" + hash.substring(0, 39);
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'TIENDA')")
                .param(email).update();
        long first = createOrder(new BigDecimal("12.50"));
        long second = createOrder(new BigDecimal("23.35"));
        doReturn("seller-a").when(gateway).seller(first);
        doReturn("seller-b").when(gateway).seller(second);
        doAnswer(invocation -> {
            Map<?, ?> request = invocation.getArgument(1);
            assertEquals(new BigDecimal("35.85"), request.get("amount"));
            assertEquals("YP", request.get("payment_method_id"));
            assertEquals("PEN", request.get("currency"));
            assertEquals("PE", request.get("country"));
            assertEquals(List.of(
                    Map.of("account_id", "seller-a", "amount", new BigDecimal("12.50")),
                    Map.of("account_id", "seller-b", "amount", new BigDecimal("23.35"))
            ), request.get("splits"));
            return ((ObjectNode) mapper.readTree(event(reference, "PENDING", "35.85")))
                    .put("redirect_url", "https://pay.dlocal.com/checkout/fixture");
        }).when(gateway).create(eq(reference), anyMap());

        String start = """
                {"token":"%s","method":"YP","name":"Cliente de prueba","document":"12345678","phone":"912345678"}
                """.formatted(token);
        runConcurrently(() -> {
            mvc.perform(post("/api/orders/guest/real-payment").contentType(MediaType.APPLICATION_JSON).content(start))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
            return null;
        });
        verify(gateway, times(1)).create(eq(reference), anyMap());
        String access = "{\"token\":\"" + token + "\"}";
        mvc.perform(post("/api/orders/guest/pay").contentType(MediaType.APPLICATION_JSON).content(access))
                .andExpect(status().isForbidden());

        String valid = event(reference, finalStatus, "35.85");
        mvc.perform(post("/api/webhooks/dlocal").contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isForbidden());
        sendNotification(event(reference, "PAID", "12.50"), 400);
        sendNotification(valid.replace("\"country\":\"PE\"", "\"country\":\"ES\""), 400);
        runConcurrently(() -> {
            sendNotification(valid, 200);
            return null;
        });
        mvc.perform(post("/api/orders/guest/real-payment/status").contentType(MediaType.APPLICATION_JSON).content(access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value(finalStatus));
        String orderStatus = "PAID".equals(finalStatus) ? "PAID" : "CANCELLED";
        assertEquals(List.of(orderStatus, orderStatus), db.sql("SELECT status FROM orders WHERE guest_checkout_hash = ? ORDER BY id")
                .param(hash).query(String.class).list());
        int expectedStock = "PAID".equals(finalStatus) ? 3 : 5;
        assertEquals(List.of(expectedStock, expectedStock),
                db.sql("SELECT stock FROM products WHERE store_id IN (?, ?) ORDER BY id")
                        .params(first, second).query(Integer.class).list());
    }

    private void runConcurrently(Callable<Void> request) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        Callable<Void> synchronizedRequest = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return request.call();
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(synchronizedRequest);
            var second = executor.submit(synchronizedRequest);
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        }
    }

    private void sendNotification(String body, int expected) throws Exception {
        String date = Instant.now().toString();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("fixture-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(("fixture-login" + date + body)
                .getBytes(StandardCharsets.UTF_8)));
        mvc.perform(post("/api/webhooks/dlocal").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-Date", date).header("Authorization", "V2-HMAC-SHA256, Signature: " + signature))
                .andExpect(status().is(expected));
    }

    private String event(String reference, String state, String amount) {
        return """
                {"order_id":"%s","id":"test-payment","amount":%s,"currency":"PEN","country":"PE","status":"%s"}
                """.formatted(reference, amount, state);
    }

    private long createOrder(BigDecimal amount) {
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        db.sql("INSERT INTO stores (name, owner_id, status, country_code, currency_code) VALUES ('Tienda de prueba', ?, 'ACTIVE', 'PE', 'PEN')")
                .param(owner).update();
        long store = db.sql("SELECT MAX(id) FROM stores WHERE owner_id = ?").param(owner).query(Long.class).single();
        db.sql("""
                INSERT INTO orders (guest_email, guest_checkout_hash, store_id, status, total, created_at, currency_code, destination_country_code)
                VALUES ('buyer@example.test', ?, ?, 'PENDING', ?, NOW(), 'PEN', 'PE')
                """).params(hash, store, amount).update();
        db.sql("INSERT INTO products (name, precio, stock, version, store_id, currency_code) VALUES ('Producto', ?, 3, 0, ?, 'PEN')")
                .params(amount, store).update();
        db.sql("""
                INSERT INTO order_items (order_id, product_id, store_id, cantidad, unit_price, subtotal)
                SELECT orders.id, products.id, orders.store_id, 2, orders.total / 2, orders.total
                FROM orders JOIN products ON orders.store_id = products.store_id
                WHERE orders.guest_checkout_hash = ? AND orders.store_id = ?
                """).params(hash, store).update();
        return store;
    }
}
