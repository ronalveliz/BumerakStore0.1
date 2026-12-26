package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class DlocalGateway {
    private final Environment env;
    private final JsonMapper mapper;
    private final RestClient client;

    public DlocalGateway(Environment env, JsonMapper mapper) {
        this.env = env;
        this.mapper = mapper;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(15));
        String host = mode().equals("live") ? "https://api.dlocal.com" : "https://sandbox.dlocal.com";
        this.client = RestClient.builder().baseUrl(host).requestFactory(factory).build();
    }

    public boolean supports(String countryCode, String currencyCode) {
        return "PE".equals(countryCode) && "PEN".equals(currencyCode);
    }

    public boolean real() {
        return "live".equals(mode()) || "sandbox".equals(mode());
    }

    public String mode() {
        return switch (setting("DLOCAL_MODE")) {
            case "live" -> "true".equalsIgnoreCase(setting("DLOCAL_LIVE_ENABLED")) ? "live" : "disabled";
            case "sandbox" -> "sandbox";
            case "demo" -> "demo";
            default -> "disabled";
        };
    }

    public String seller(long storeId) {
        String seller = setting("DLOCAL_SELLER_" + storeId);
        if (seller.isBlank()) throw new BusinessException("Hay una tienda del carrito sin cuenta de cobro habilitada");
        return seller;
    }

    public void assertConfigured() {
        if (!real()
                || setting("DLOCAL_LOGIN").isBlank() || setting("DLOCAL_TRANS_KEY").isBlank()
                || setting("DLOCAL_SECRET").isBlank()) {
            throw new BusinessException("Los pagos de Perú todavía no están configurados");
        }
    }

    public String callbackUrl() {
        return publicOrigin("DLOCAL_FRONTEND_ORIGIN") + "/guest-payment";
    }

    public String webhookUrl() {
        return publicOrigin("DLOCAL_BACKEND_ORIGIN") + "/api/webhooks/dlocal";
    }

    public JsonNode create(String reference, Map<String, Object> request) {
        assertConfigured();
        String body = mapper.writeValueAsString(request);
        String date = Instant.now().toString();
        try {
            return client.post().uri("/payments").contentType(MediaType.APPLICATION_JSON)
                    .header("X-Date", date).header("X-Version", "2.1").header("User-Agent", "BumerakStore")
                    .header("X-Login", setting("DLOCAL_LOGIN")).header("X-Trans-Key", setting("DLOCAL_TRANS_KEY"))
                    .header("X-Idempotency-Key", reference).header("Authorization", signature(date, body))
                    .body(body).retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            throw new BusinessException("La pasarela no confirmó la operación. Vuelve a consultar esta misma compra.");
        }
    }

    public void verifyWebhook(String date, String body, String authorization) {
        assertConfigured();
        if (date == null || authorization == null || !MessageDigest.isEqual(
                signature(date, body).getBytes(StandardCharsets.UTF_8),
                authorization.getBytes(StandardCharsets.UTF_8))) {
            throw new ForbiddenException("Firma del pago inválida");
        }
    }

    private String signature(String date, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(setting("DLOCAL_SECRET").getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((setting("DLOCAL_LOGIN") + date + body).getBytes(StandardCharsets.UTF_8));
            return "V2-HMAC-SHA256, Signature: " + HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String publicOrigin(String key) {
        try {
            URI uri = URI.create(setting(key));
            if ("https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    && uri.getQuery() == null && uri.getFragment() == null
                    && (uri.getPath().isEmpty() || uri.getPath().equals("/"))) {
                return uri.getScheme() + "://" + uri.getAuthority();
            }
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("La URL pública de pagos no es válida");
        }
        throw new BusinessException("Configura la URL pública HTTPS de pagos");
    }

    private String setting(String key) {
        return env.getProperty(key, "");
    }
}
