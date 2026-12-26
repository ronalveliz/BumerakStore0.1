package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.service.WhatsAppCloud;
import com.BumerakStore.Backend.service.WhatsAppInbox;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequiredArgsConstructor
public class WhatsAppController {
    private static final String WEBHOOK = "/api/webhooks/whatsapp";
    private static final String INBOX = "/api/stores/{storeId}/whatsapp/inbox";
    private static final String CONVERSATION = INBOX + "/{conversationId}";

    private final WhatsAppCloud cloud;
    private final WhatsAppInbox inbox;
    private final JsonMapper mapper;

    public record Reply(@NotBlank @Size(max = 4096) String body) {}
    public record NewCase(@NotBlank @Size(max = 10) String kind,
                          @NotBlank @Size(max = 160) String title, @NotBlank @Size(max = 4096) String details) {}
    public record CaseUpdate(@NotBlank @Size(max = 160) String title, @NotBlank @Size(max = 4096) String details,
                             @NotBlank @Size(max = 12) String status,
                             @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal amount) {}

    @GetMapping(value = WEBHOOK, produces = "text/plain")
    public String verify(@RequestParam("hub.mode") String mode, @RequestParam("hub.verify_token") String token,
                         @RequestParam("hub.challenge") String challenge) {
        return cloud.verify(mode, token, challenge);
    }

    @PostMapping(WEBHOOK)
    public void webhook(@RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
                        @RequestBody byte[] body) {
        cloud.verifySignature(body, signature);
        JsonNode payload;
        try {
            payload = mapper.readTree(body);
        } catch (JacksonException ex) {
            throw new BusinessException("JSON de WhatsApp inválido");
        }
        inbox.ingest(payload);
    }

    @GetMapping(INBOX)
    public WhatsAppInbox.Inbox list(@PathVariable long storeId) {
        return inbox.list(storeId);
    }

    @GetMapping("/api/whatsapp/stores")
    public java.util.List<WhatsAppInbox.StoreOption> stores() {
        return inbox.stores();
    }

    @GetMapping(CONVERSATION)
    public WhatsAppInbox.History history(@PathVariable long storeId, @PathVariable long conversationId) {
        return inbox.history(storeId, conversationId);
    }

    @PostMapping(CONVERSATION + "/messages")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reply(@PathVariable long storeId, @PathVariable long conversationId, @Valid @RequestBody Reply reply) {
        inbox.reply(storeId, conversationId, reply.body());
    }

    @PostMapping(CONVERSATION + "/cases")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void create(@PathVariable long storeId, @PathVariable long conversationId, @Valid @RequestBody NewCase item) {
        inbox.createCase(storeId, conversationId, item.kind(), item.title(), item.details());
    }

    @PutMapping(CONVERSATION + "/cases/{caseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long storeId, @PathVariable long conversationId, @PathVariable long caseId,
                       @Valid @RequestBody CaseUpdate item) {
        inbox.updateCase(storeId, conversationId, caseId, item.title(), item.details(), item.status(), item.amount());
    }
}
