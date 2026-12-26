package com.BumerakStore.Backend.service;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.mail.store-encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@AutoConfigureMockMvc
@Transactional
class StoreSettingsTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient db;
    @MockitoSpyBean StoreGmailService gmail;

    @Test
    void testsGmailBeforeSavingEncryptedCredentialsForTheOwner() throws Exception {
        String owner = createOwner();
        String storeEmail = "ventas@example.test";
        long store = createStore(owner, "Tienda Gmail");
        db.sql("UPDATE stores SET contact_email = ? WHERE id = ?").params(storeEmail, store).update();
        String settings = "/api/stores/" + store + "/settings";
        String endpoint = settings + "/gmail";
        String password = "abcdefghijklmnop";
        String body = "{\"appPassword\":\"abcd efgh ijkl mnop\"}";
        JavaMailSenderImpl sender = mock(JavaMailSenderImpl.class);
        doReturn(sender).when(gmail).gmailSender(storeEmail, password);
        doThrow(new MailAuthenticationException("fixture")).doNothing().when(sender).send(any(SimpleMailMessage.class));

        mvc.perform(put(endpoint).with(user(createOwner())).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(put(endpoint).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        mvc.perform(get(endpoint).with(user(owner))).andExpect(jsonPath("$.connected").value(false));
        mvc.perform(put(endpoint).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.connected").value(true))
                .andExpect(jsonPath("$.appPassword").doesNotExist());

        String encrypted = db.sql("SELECT encrypted_password FROM store_gmail_credentials WHERE store_id = ?")
                .param(store).query(String.class).single();
        assertNotEquals(password, encrypted);
        assertEquals(password, gmail.decrypt(store, storeEmail, encrypted));
        assertThrows(org.springframework.mail.MailPreparationException.class,
                () -> gmail.decrypt(store + 1, storeEmail, encrypted));
        assertSame(sender, gmail.senderFor(store, storeEmail).orElseThrow());

        mvc.perform(delete(endpoint).with(user(owner))).andExpect(status().isNoContent());
        mvc.perform(get(endpoint).with(user(owner))).andExpect(jsonPath("$.connected").value(false));
        mvc.perform(put(endpoint).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(put(settings).with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"store\":{\"name\":\"Tienda Gmail\",\"contactEmail\":\"otro@example.test\"}}"))
                .andExpect(status().isOk());
        assertEquals(0, db.sql("SELECT COUNT(*) FROM store_gmail_credentials WHERE store_id = ?")
                .param(store).query(Integer.class).single());
    }

    @Test
    void savesPrivatePaymentDetailsPerStoreAndAllowsRemovingThem() throws Exception {
        String owner = createOwner();
        String otherOwner = createOwner();
        long store = createStore(owner, "Una tienda");
        long secondStore = createStore(owner, "Otra tienda");
        String api = "/api/stores/" + store;
        String settings = api + "/settings";
        String body = """
                {"store":{"name":"Nombre actualizado","description":"Catálogo","whatsappNumber":"+51955555555",
                          "contactEmail":"ventas@example.test"},
                 "bankName":"Banco de prueba","accountHolder":"Titular",
                 "accountNumber":"00123456789","yapeNumber":"+51912345678"}
                """;

        mvc.perform(put(settings).with(user(otherOwner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(put(settings).with(user(owner)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.yapeNumber").value("912345678"));
        mvc.perform(get(settings).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contactEmail").value("ventas@example.test"))
                .andExpect(jsonPath("$.accountNumber").value("00123456789"));
        mvc.perform(get(settings).with(user(otherOwner))).andExpect(status().isForbidden());
        mvc.perform(get(api)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nombre actualizado"))
                .andExpect(jsonPath("$.whatsappNumber").value("51955555555"))
                .andExpect(jsonPath("$.contactEmail").doesNotExist())
                .andExpect(jsonPath("$.accountNumber").doesNotExist())
                .andExpect(jsonPath("$.payoutAccountNumber").doesNotExist())
                .andExpect(jsonPath("$.yapeNumber").doesNotExist());
        mvc.perform(get("/api/stores/" + secondStore + "/settings").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").doesNotExist());

        mvc.perform(put(settings).with(user(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"store\":{\"name\":\"Nombre actualizado\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").doesNotExist())
                .andExpect(jsonPath("$.yapeNumber").doesNotExist());
    }

    private String createOwner() {
        String email = UUID.randomUUID() + "@example.test";
        db.sql("INSERT INTO users (email, password, nombre, rol) VALUES (?, 'fixture', 'Test', 'TIENDA')")
                .param(email).update();
        return email;
    }

    private long createStore(String email, String name) {
        long owner = db.sql("SELECT id FROM users WHERE email = ?").param(email).query(Long.class).single();
        db.sql("INSERT INTO stores (name, owner_id, status, country_code, currency_code) VALUES (?, ?, 'ACTIVE', 'ES', 'EUR')").params(name, owner).update();
        return db.sql("SELECT id FROM stores WHERE owner_id = ? AND name = ?")
                .params(owner, name).query(Long.class).single();
    }
}
