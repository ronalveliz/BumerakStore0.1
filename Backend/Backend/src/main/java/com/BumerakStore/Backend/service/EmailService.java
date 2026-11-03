package com.BumerakStore.Backend.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendInvoiceEmail(String to, byte[] pdfAttachment, String orderId) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(to);
            helper.setSubject("Tu Proforma de Compra #" + orderId);
            helper.setText("Gracias por tu compra en Bumerak Store. Adjuntamos la proforma de tu pedido.");

            // Adjuntamos el PDF generado
            helper.addAttachment("Proforma-" + orderId + ".pdf", new ByteArrayResource(pdfAttachment));

            mailSender.send(message);
            System.out.println("✅ Correo enviado con éxito a: " + to);
        } catch (Exception e) {
            System.err.println("❌ Error al enviar correo: " + e.getMessage());
        }
    }
}