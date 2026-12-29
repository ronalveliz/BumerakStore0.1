package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.exception.StoreSenderNotConfiguredException;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.MailException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final Environment environment;
    private final StoreGmailService gmail;
    @Value("${SMTP_FROM:${SMTP_USERNAME:}}")
    private String from;

    public void sendCartProforma(String to, Long storeId, String storeEmail, byte[] pdf) {
        sendProforma(to, storeId, storeEmail, "Proforma de tu carrito",
                "Adjuntamos la proforma con los productos y precios de tu carrito en Bumerak Store.",
                "Proforma-Carrito.pdf", pdf);
    }

    public void sendInvoiceEmail(String to, Long storeId, String storeEmail, byte[] pdfAttachment, String orderId) {
        try {
            sendProforma(to, storeId, storeEmail, "Tu Proforma de Compra #" + orderId,
                    "Gracias por tu compra en Bumerak Store. Adjuntamos la proforma de tu pedido.",
                    "Proforma-" + orderId + ".pdf", pdfAttachment);
        } catch (MailException ex) {
            log.warn("No se pudo enviar la proforma del pedido {} por SMTP ({})", orderId, ex.getClass().getSimpleName());
        }
    }

    private void sendProforma(String to, Long storeId, String storeEmail, String subject, String body, String filename, byte[] pdf) {
        Optional<JavaMailSender> connectedSender = gmail.senderFor(storeId, storeEmail);
        if (connectedSender.isEmpty() && Boolean.parseBoolean(environment.getProperty("BUMERAK_SMTP_DISABLED"))) {
            throw new MailPreparationException("Correo general sin configurar");
        }
        JavaMailSender transport = connectedSender.orElse(mailSender);
        String sender = connectedSender.isPresent() ? storeEmail : resolveSender(storeId, storeEmail);
        try {
            MimeMessage message = transport.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (sender != null && !sender.isBlank()) {
                helper.setFrom(sender);
            }
            helper.setTo(to);
            if (storeEmail != null && !storeEmail.isBlank()) {
                helper.setReplyTo(sender);
            }
            helper.setSubject(subject);
            helper.setText(body);
            helper.addAttachment(filename, new ByteArrayResource(pdf), "application/pdf");
            transport.send(message);
        } catch (MessagingException ex) {
            throw new MailPreparationException("No se pudo preparar la proforma", ex);
        }
    }

    private String resolveSender(Long storeId, String storeEmail) {
        if (storeEmail == null || storeEmail.isBlank()) {
            return from;
        }
        String configured = environment.getProperty("SMTP_STORE_FROM_" + storeId, "").strip();
        if (!configured.equalsIgnoreCase(storeEmail)) {
            log.warn("El remitente SMTP de la tienda {} falta o no coincide con el correo guardado", storeId);
            throw new StoreSenderNotConfiguredException();
        }
        return configured;
    }
}
