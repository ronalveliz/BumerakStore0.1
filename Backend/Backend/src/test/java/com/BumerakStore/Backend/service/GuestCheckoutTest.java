package com.BumerakStore.Backend.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "app.admin.bootstrap-enabled=true",
        "ADMIN_BOOTSTRAP_EMAIL=bootstrap@example.test",
        "ADMIN_BOOTSTRAP_PASSWORD=fixture-admin-password"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
@Transactional
class GuestCheckoutTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @Autowired EntityManager entityManager;
    @Autowired JsonMapper json;
    @MockitoBean EmailService emailService;

    @Test
    void registersCustomerAndSavesDomesticOrderInStoreCurrency() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String registration = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"fixture-password","nombre":"Comprador"}
                """.formatted(email)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String auth = "Bearer " + json.readTree(registration).path("token").asText();
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"bootstrap@example.test","password":"fixture-admin-password"}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String adminAuth = "Bearer " + json.readTree(login).path("token").asText();
        String storeBody = mvc.perform(post("/api/stores/request").header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Tienda Perú","countryCode":"PE","currencyCode":"PEN"}
                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long store = json.readTree(storeBody).path("id").asLong();
        mvc.perform(put("/api/stores/{id}/approve", store).header("Authorization", adminAuth))
                .andExpect(status().isOk());
        String productBody = mvc.perform(post("/api/products").header("Authorization", adminAuth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Producto","precio":10,"stock":3,"storeId":%d}
                """.formatted(store)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.currencyCode").value("PEN"))
                .andReturn().getResponse().getContentAsString();
        long product = json.readTree(productBody).path("id").asLong();
        mvc.perform(multipart("/api/products/upload").header("Authorization", adminAuth)
                .param("name", "Producto con imagen").param("description", "")
                .param("precio", "10").param("stock", "3").param("storeId", Long.toString(store)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.currencyCode").value("PEN"));
        mvc.perform(post("/api/products/bulk").header("Authorization", adminAuth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                [{"name":"Producto importado","precio":10,"stock":3,"storeId":%d}]
                """.formatted(store)))
                .andExpect(status().isOk());
        assertEquals(3, db.sql("SELECT COUNT(*) FROM products WHERE store_id = ? AND currency_code = 'PEN'")
                .param(store).query(Integer.class).single());

        mvc.perform(post("/api/cart/items").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":" + product + ",\"cantidad\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencyCode").value("PEN"));
        // MockMvc shares the test transaction. Reload the cart as a new HTTP request would.
        entityManager.flush();
        entityManager.clear();
        String orderBody = mvc.perform(post("/api/orders").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"destinationCountryCode":"PE","address":"Calle de prueba 123",
                         "phone":"+51912345678","requestKey":"%s"}
                        """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currencyCode").value("PEN"))
                .andExpect(jsonPath("$.destinationCountryCode").value("PE"))
                .andReturn().getResponse().getContentAsString();
        long order = json.readTree(orderBody).path("id").asLong();
        // OrderManagement already flushes the order and cart before inserting delivery data.
        entityManager.clear();
        mvc.perform(get("/api/cart").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(put("/api/orders/{id}/pay", order).header("Authorization", auth))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/orders/{id}/pay", order).header("Authorization", adminAuth))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/orders/{id}/pay", order)).andExpect(status().isForbidden());
        assertEquals("PENDING", db.sql("SELECT status FROM orders WHERE id = ?")
                .param(order).query(String.class).single());
        mvc.perform(get("/api/stores/{id}/sales", store).header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(order))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].currencyCode").value("PEN"))
                .andExpect(jsonPath("$[0].guestEmail").doesNotExist());
        mvc.perform(get("/api/stores/{id}/sales", store).header("Authorization", adminAuth))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stores/{id}/sales", store)).andExpect(status().isForbidden());
        String other = UUID.randomUUID() + "@example.test";
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Otro', 'TIENDA')")
                .param(other).update();
        mvc.perform(get("/api/stores/{id}/sales", store).with(user(other).roles("TIENDA")))
                .andExpect(status().isForbidden());
        assertEquals(1, db.sql("SELECT COUNT(*) FROM orders WHERE user_id = ? AND currency_code = 'PEN' AND destination_country_code = 'PE'")
                .param(owner).query(Integer.class).single());
    }

    @Test
    void rejectsForeignDeliveryAndMismatchedProductCurrencyWithoutReservingStock() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'TIENDA')")
                .param(email).update();
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        long store = createStore(owner, "Tienda Perú", "PE", "PEN");
        long product = createProduct(store, "EUR");
        String body = """
                {"guestEmail":"%s","storeId":%d,"destinationCountryCode":"%s",
                 "items":[{"productId":%d,"cantidad":1}]}
                """;
        mvc.perform(post("/api/orders/guest").contentType(MediaType.APPLICATION_JSON)
                .content(body.formatted(email, store, "ES", product)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El país de entrega debe coincidir con el país de la tienda."));
        mvc.perform(post("/api/orders/guest").contentType(MediaType.APPLICATION_JSON)
                .content(body.formatted(email, store, "PE", product)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La moneda del producto debe coincidir con la moneda de la tienda."));
        assertEquals(5, db.sql("SELECT stock FROM products WHERE id = ?")
                .param(product).query(Integer.class).single());
    }

    @Test
    void paysBothStoresWithoutLoginAndRetriesWithoutDuplicatingOrders() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'TIENDA')")
                .param(email).update();
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        long firstStore = createStore(owner, "Primera", "PE", "PEN");
        long secondStore = createStore(owner, "Segunda", "PE", "PEN");
        long firstProduct = createProduct(firstStore, "PEN");
        long secondProduct = createProduct(secondStore, "PEN");
        String token = "a".repeat(64);
        String checkout = """
                {"token":"%s","orders":[
                  {"guestEmail":"%s","storeId":%d,"destinationCountryCode":"PE","items":[{"productId":%d,"cantidad":1}]},
                  {"guestEmail":"%s","storeId":%d,"destinationCountryCode":"PE","items":[{"productId":%d,"cantidad":2}]}
                ]}
                """.formatted(token, email, firstStore, firstProduct, email, secondStore, secondProduct);
        createCheckout(checkout);
        createCheckout(checkout);
        entityManager.flush();
        assertEquals(2, db.sql("SELECT COUNT(*) FROM orders WHERE guest_email = ?")
                .param(email).query(Integer.class).single());
        assertEquals(3, db.sql("SELECT stock FROM products WHERE id = ?")
                .param(secondProduct).query(Integer.class).single());

        pay(token);
        pay(token);
        mvc.perform(get("/api/stores/{id}/sales", firstStore).with(user(email).roles("TIENDA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PAID"))
                .andExpect(jsonPath("$[0].total").value(12.0));
        mvc.perform(post("/api/orders/guest/pay").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + "b".repeat(64) + "\"}"))
                .andExpect(status().isNotFound());
    }

    private void createCheckout(String body) throws Exception {
        mvc.perform(post("/api/orders/guest/checkout").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("PEN"))
                .andExpect(jsonPath("$.realPayment").value(false))
                .andExpect(jsonPath("$.orders.length()").value(2))
                .andExpect(jsonPath("$.orders[0].storeName").value("Primera"))
                .andExpect(jsonPath("$.orders[1].storeName").value("Segunda"))
                .andExpect(jsonPath("$.orders[0].status").value("PENDING"))
                .andExpect(jsonPath("$.orders[1].total").value(24.0));
    }

    private void pay(String token) throws Exception {
        mvc.perform(post("/api/orders/guest/pay").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("PEN"))
                .andExpect(jsonPath("$.orders[0].status").value("PAID"))
                .andExpect(jsonPath("$.orders[1].status").value("PAID"));
    }

    private long createStore(long owner, String name, String country, String currency) {
        db.sql("INSERT INTO stores (name, owner_id, status, country_code, currency_code) VALUES (?, ?, 'ACTIVE', ?, ?)")
                .params(name, owner, country, currency).update();
        return db.sql("SELECT id FROM stores WHERE owner_id = ? AND name = ?")
                .params(owner, name).query(Long.class).single();
    }

    private long createProduct(long store, String currency) {
        db.sql("INSERT INTO products (name, precio, stock, version, store_id, currency_code) VALUES ('Producto', 12, 5, 0, ?, ?)")
                .params(store, currency).update();
        return db.sql("SELECT id FROM products WHERE store_id = ?").param(store).query(Long.class).single();
    }
}
