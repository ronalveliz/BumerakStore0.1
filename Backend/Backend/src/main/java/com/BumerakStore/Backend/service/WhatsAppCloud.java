package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.env.Environment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@Component
public class WhatsAppCloud {
    private final Environment environment;
    private final RestClient client;

    public WhatsAppCloud(Environment environment) {
        this.environment = environment;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl("https://graph.facebook.com").requestFactory(factory).build();
    }

    public boolean canSend(long storeId) {
        return setting("WHATSAPP_GRAPH_VERSION").matches("v[0-9]+\\.[0-9]+")
                && !setting("WHATSAPP_TOKEN_" + storeId).isBlank();
    }

    public String verify(String mode, String token, String challenge) {
        String expected = setting("WHATSAPP_VERIFY_TOKEN");
        if (!"subscribe".equals(mode) || expected.isBlank() || !equal(expected, token)) {
            throw new ForbiddenException("Verificación de WhatsApp rechazada");
        }
        return challenge;
    }

    public void verifySignature(byte[] body, String signature) {
        String secret = setting("WHATSAPP_APP_SECRET");
        if (secret.isBlank() || signature == null) {
            throw new ForbiddenException("Firma de WhatsApp requerida");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
            if (!equal(expected, signature)) {
                throw new ForbiddenException("Firma de WhatsApp inválida");
            }
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC-SHA256 no disponible", ex);
        }
    }

    public String sendText(long storeId, String phoneId, String contact, String body) {
        if (!canSend(storeId)) {
            throw new BusinessException("Falta configurar el envío de WhatsApp para esta tienda");
        }
        JsonNode response;
        try {
            response = client.post().uri("/{version}/{phoneId}/messages",
                            setting("WHATSAPP_GRAPH_VERSION"), phoneId)
                    .headers(headers -> headers.setBearerAuth(setting("WHATSAPP_TOKEN_" + storeId)))
                    .body(Map.of("messaging_product", "whatsapp", "to", contact, "type", "text",
                            "text", Map.of("body", body)))
                    .retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new BusinessException("Meta no confirmó el envío. Comprueba WhatsApp antes de volver a enviarlo.");
        }
        String id = response == null ? "" : response.path("messages").path(0).path("id").asText("");
        if (id.isBlank()) {
            throw new BusinessException("Meta no devolvió un identificador de mensaje");
        }
        return id;
    }

    private String setting(String name) {
        return environment.getProperty(name, "");
    }

    private boolean equal(String expected, String provided) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }
}
