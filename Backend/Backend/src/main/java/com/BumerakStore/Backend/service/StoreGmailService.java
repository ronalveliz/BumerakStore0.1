package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StoreGmailService {
    public record Connection(boolean connected) {}

    private final JdbcClient db;
    private final StoreAccessService access;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.mail.store-encryption-key:}")
    private String encryptionKey;

    public Connection status(Long storeId) {
        Store store = ownedStore(storeId, access.getCurrentUser());
        return new Connection(storedPassword(storeId, store.getContactEmail()).isPresent());
    }

    public Connection connect(Long storeId, String suppliedPassword) {
        User user = access.getCurrentUser();
        Store store = ownedStore(storeId, user);
        String email = store.getContactEmail();
        if (email == null || email.isBlank()) {
            throw new BusinessException("Guarda el correo de la tienda antes de conectar Gmail.");
        }
        String password = suppliedPassword.replace(" ", "");
        if (!password.matches("[A-Za-z0-9]{16}")) {
            throw new BusinessException("Introduce una contraseña de aplicación de Google de 16 caracteres.");
        }
        String encrypted = encrypt(storeId, email, password);

        var test = new SimpleMailMessage();
        test.setFrom(email);
        test.setTo(email);
        test.setSubject("Prueba de correo de Bumerak");
        test.setText("Gmail aceptó la conexión SMTP de tu tienda.");
        try {
            gmailSender(email, password).send(test);
        } catch (MailAuthenticationException ex) {
            throw new BusinessException("Google rechazó la conexión. Revisa el correo y la contraseña de aplicación.");
        } catch (MailException ex) {
            throw new MailPreparationException("No se pudo enviar el correo de prueba.");
        }

        int updated = db.sql("""
                INSERT INTO store_gmail_credentials (store_id, email, encrypted_password)
                SELECT id, contact_email, :encrypted FROM stores
                WHERE id = :storeId AND owner_id = :ownerId AND contact_email = :email
                ON CONFLICT (store_id) DO UPDATE SET email = EXCLUDED.email, encrypted_password = EXCLUDED.encrypted_password
                """).param("storeId", storeId).param("ownerId", user.getId()).param("email", email)
                .param("encrypted", encrypted).update();
        if (updated == 0) {
            throw new BusinessException("El correo de la tienda cambió. Recarga los ajustes y vuelve a conectar Gmail.");
        }
        return new Connection(true);
    }

    public void disconnect(Long storeId) {
        ownedStore(storeId, access.getCurrentUser());
        clear(storeId);
    }

    void clear(Long storeId) {
        db.sql("DELETE FROM store_gmail_credentials WHERE store_id = :storeId").param("storeId", storeId).update();
    }

    Optional<JavaMailSender> senderFor(Long storeId, String email) {
        return storedPassword(storeId, email).map(encrypted -> gmailSender(email, decrypt(storeId, email, encrypted)));
    }

    private Optional<String> storedPassword(Long storeId, String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return db.sql("""
                SELECT encrypted_password FROM store_gmail_credentials
                WHERE store_id = :storeId AND email = :email
                """).param("storeId", storeId).param("email", email).query(String.class).optional();
    }

    private Store ownedStore(Long storeId, User user) {
        Store store = access.getStore(storeId);
        if (!access.isOwner(user, store)) {
            throw new ForbiddenException("Solo el propietario puede gestionar el correo de la tienda.");
        }
        return store;
    }

    JavaMailSenderImpl gmailSender(String email, String password) {
        var sender = new JavaMailSenderImpl();
        sender.setHost("smtp.gmail.com");
        sender.setPort(587);
        sender.setUsername(email);
        sender.setPassword(password);
        var properties = sender.getJavaMailProperties();
        properties.setProperty("mail.smtp.auth", "true");
        properties.setProperty("mail.smtp.starttls.enable", "true");
        properties.setProperty("mail.smtp.starttls.required", "true");
        properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        properties.setProperty("mail.smtp.connectiontimeout", "10000");
        properties.setProperty("mail.smtp.timeout", "10000");
        properties.setProperty("mail.smtp.writetimeout", "10000");
        return sender;
    }

    String encrypt(Long storeId, String email, String password) {
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        byte[] ciphertext = crypt(Cipher.ENCRYPT_MODE, storeId, email, nonce, password.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + ciphertext.length)
                .put(nonce).put(ciphertext).array());
    }

    String decrypt(Long storeId, String email, String ciphertext) {
        try {
            ByteBuffer data = ByteBuffer.wrap(Base64.getDecoder().decode(ciphertext));
            if (data.remaining() < 28) {
                throw new IllegalArgumentException();
            }
            byte[] nonce = new byte[12];
            data.get(nonce);
            byte[] encrypted = new byte[data.remaining()];
            data.get(encrypted);
            return new String(crypt(Cipher.DECRYPT_MODE, storeId, email, nonce, encrypted), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new MailPreparationException("La credencial de Gmail no se puede leer.");
        }
    }

    private byte[] crypt(int mode, Long storeId, String email, byte[] nonce, byte[] value) {
        try {
            byte[] key = Base64.getDecoder().decode(encryptionKey);
            if (key.length != 32) {
                throw new IllegalArgumentException();
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce));
            cipher.updateAAD((storeId + "\n" + email).getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(value);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new MailPreparationException("No se pudo cifrar o recuperar la credencial de Gmail.");
        }
    }
}
