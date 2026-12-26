package com.BumerakStore.Backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Transactional
class WhatsAppInboxTest {
    @Autowired JdbcClient db;
    @Autowired WhatsAppInbox inbox;
    @Autowired JsonMapper mapper;

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validatesWebhookChallengeAndRejectsAlteredPayloads() {
        var cloud = new WhatsAppCloud(new MockEnvironment()
                .withProperty("WHATSAPP_APP_SECRET", "key")
                .withProperty("WHATSAPP_VERIFY_TOKEN", "verification"));
        assertEquals("123", cloud.verify("subscribe", "verification", "123"));
        assertThrows(ForbiddenException.class, () -> cloud.verify("subscribe", "wrong", "123"));
        String signature = "sha256=f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8";
        byte[] body = "The quick brown fox jumps over the lazy dog".getBytes(StandardCharsets.UTF_8);
        assertDoesNotThrow(() -> cloud.verifySignature(body, signature));
        body[0] = 't';
        assertThrows(ForbiddenException.class, () -> cloud.verifySignature(body, signature));
    }

    @Test
    void routesByNumberDeduplicatesMessagesAndProtectsConversationsAndCases() {
        String firstOwner = newOwner();
        String secondOwner = newOwner();
        long firstStore = newStore(firstOwner);
        long secondStore = newStore(secondOwner);
        String firstPhone = Long.toString(firstStore);
        String secondPhone = Long.toString(secondStore);

        receive(firstPhone, "wamid.first", 200, "Presupuesto");
        receive(firstPhone, "wamid.first", 200, "Presupuesto");
        receive(firstPhone, "wamid.older", 100, "Hola");
        receive(secondPhone, "wamid.second", 300, "Incidencia");

        login(firstOwner);
        assertEquals(List.of(firstStore), inbox.stores().stream().map(WhatsAppInbox.StoreOption::id).toList());
        var first = inbox.list(firstStore).conversations().getFirst();
        assertEquals(200, first.lastInboundAt());
        assertEquals(List.of("Hola", "Presupuesto"), inbox.history(firstStore, first.id()).messages()
                .stream().map(WhatsAppInbox.Message::body).toList());
        assertThrows(BusinessException.class, () -> inbox.reply(firstStore, first.id(), "Hola"));
        inbox.createCase(firstStore, first.id(), "QUOTE", "Equipo", "Oferta");
        long caseId = inbox.history(firstStore, first.id()).cases().getFirst().id();
        inbox.updateCase(firstStore, first.id(), caseId, "Equipo", "Oferta final", "READY", new BigDecimal("25.00"));
        assertEquals(new BigDecimal("25.00"), inbox.history(firstStore, first.id()).cases().getFirst().amount());
        assertThrows(ForbiddenException.class, () -> inbox.list(secondStore));

        login(secondOwner);
        var second = inbox.list(secondStore).conversations().getFirst();
        assertEquals("Incidencia", inbox.history(secondStore, second.id()).messages().getFirst().body());
        assertThrows(ResourceNotFoundException.class, () -> inbox.history(secondStore, first.id()));
        assertThrows(ResourceNotFoundException.class,
                () -> inbox.updateCase(secondStore, second.id(), caseId, "Equipo", "Oferta", "READY", null));
    }

    private String newOwner() {
        String email = UUID.randomUUID() + "@example.test";
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'TIENDA')")
                .param(email).update();
        return email;
    }

    private long newStore(String email) {
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        db.sql("INSERT INTO stores (name, owner_id, status, country_code, currency_code) VALUES ('Tienda de prueba', ?, 'ACTIVE', 'ES', 'EUR')")
                .param(owner).update();
        long store = db.sql("SELECT id FROM stores WHERE owner_id = ?").param(owner).query(Long.class).single();
        db.sql("INSERT INTO whatsapp_store_config (store_id, phone_number_id) VALUES (?, ?)")
                .params(store, Long.toString(store)).update();
        return store;
    }

    private void login(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(email, null, List.of()));
    }

    private void receive(String phone, String message, int timestamp, String text) {
        inbox.ingest(mapper.readTree("""
                {"object":"whatsapp_business_account","entry":[{"changes":[{"field":"messages",
                "value":{"metadata":{"phone_number_id":"%s"},"messages":[{"id":"%s","from":"34600000000",
                "timestamp":"%d","type":"text","text":{"body":"%s"}}]}}]}]}
                """.formatted(phone, message, timestamp, text)));
    }
}
