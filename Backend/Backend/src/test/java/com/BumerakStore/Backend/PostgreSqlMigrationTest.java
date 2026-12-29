package com.BumerakStore.Backend;

import com.BumerakStore.Backend.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PostgreSqlMigrationTest {
    @Autowired JdbcClient db;
    @Autowired UserRepository users;

    @Test
    void migratedOnPostgresWithSequencesAndCaseInsensitiveLogin() {
        assertTrue(db.sql("SELECT version()").query(String.class).single().startsWith("PostgreSQL"));
        String email = UUID.randomUUID() + "@Demo.invalid";
        Long id = db.sql("INSERT INTO users(email, password, nombre, rol) VALUES (?, 'fixture','Prueba','USER') RETURNING id")
                .param(email).query(Long.class).single();
        String otherCase = email.toLowerCase(java.util.Locale.ROOT);
        assertTrue(users.existsByEmail(otherCase));
        assertEquals(id, users.findByEmail(otherCase).orElseThrow().getId());
        assertEquals(0, db.sql("INSERT INTO users(email,password,nombre,rol) VALUES (?, 'fixture','Otra','USER') ON CONFLICT DO NOTHING")
                .param(otherCase).update());
    }

    @Test
    void buyerPaymentDetailsStartPrivate() {
        Long owner = db.sql("INSERT INTO users(email,password,nombre,rol) VALUES (?, 'fixture','Tienda','TIENDA') RETURNING id")
                .param(UUID.randomUUID() + "@demo.invalid").query(Long.class).single();
        assertTrue(db.sql("""
                INSERT INTO stores(name,owner_id,country_code,currency_code) VALUES ('Demo',?,'PE','PEN')
                RETURNING NOT show_bank_to_buyer AND NOT show_yape_to_buyer
                """).param(owner).query(Boolean.class).single());
    }
}
