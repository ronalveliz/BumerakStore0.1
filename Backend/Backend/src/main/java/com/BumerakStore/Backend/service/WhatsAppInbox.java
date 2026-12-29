package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class WhatsAppInbox {
    private static final long REPLY_WINDOW_SECONDS = 86_400;
    private final JdbcClient db;
    private final StoreAccessService access;
    private final WhatsAppCloud cloud;

    public record Conversation(long id, String contact, long lastMessageAt, long lastInboundAt) {}
    public record Message(long id, String direction, String body, long sentAt) {}
    public record CaseFile(long id, String kind, String title, String details, String status, BigDecimal amount) {}
    public record Inbox(String phoneNumberId, boolean sendingEnabled, List<Conversation> conversations) {}
    public record History(Conversation conversation, List<Message> messages, List<CaseFile> cases) {}
    public record StoreOption(long id, String name) {}

    public List<StoreOption> stores() {
        var user = access.getCurrentUser();
        return db.sql("""
                SELECT s.id, s.name FROM stores s
                WHERE ? = TRUE OR s.owner_id = ? OR EXISTS (
                    SELECT 1 FROM store_employees e WHERE e.store_id = s.id AND e.user_id = ?
                )
                ORDER BY s.name, s.id
                """).params(access.isAdmin(user), user.getId(), user.getId()).query(StoreOption.class).list();
    }

    public Inbox list(long storeId) {
        access.assertCanManageStore(storeId);
        String phoneId = phoneId(storeId);
        return new Inbox(phoneId, phoneId != null && cloud.canSend(storeId), db.sql("""
                SELECT id, contact, last_message_at, last_inbound_at FROM whatsapp_conversations
                WHERE store_id = ? ORDER BY last_message_at DESC, id DESC
                """).param(storeId).query(Conversation.class).list());
    }

    public History history(long storeId, long id) {
        Conversation conversation = conversation(storeId, id);
        List<Message> messages = db.sql("""
                SELECT id, direction, body, sent_at FROM whatsapp_messages
                WHERE conversation_id = ? ORDER BY sent_at, id
                """).param(id).query(Message.class).list();
        List<CaseFile> cases = db.sql("""
                SELECT id, kind, title, details, status, amount FROM whatsapp_cases
                WHERE conversation_id = ? ORDER BY id DESC
                """).param(id).query(CaseFile.class).list();
        return new History(conversation, messages, cases);
    }

    @Transactional
    public void reply(long storeId, long id, String body) {
        Conversation conversation = conversation(storeId, id);
        long now = Instant.now().getEpochSecond();
        if (conversation.lastInboundAt() <= now - REPLY_WINDOW_SECONDS) {
            throw new BusinessException("La ventana de 24 horas ha caducado. Espera un nuevo mensaje del cliente.");
        }
        String phoneId = phoneId(storeId);
        if (phoneId == null) {
            throw new BusinessException("El número de WhatsApp no está configurado");
        }
        String metaId = cloud.sendText(storeId, phoneId, conversation.contact(), body);
        saveMessage(id, metaId, "OUT", body, now);
        db.sql("UPDATE whatsapp_conversations SET last_message_at = GREATEST(last_message_at, ?) WHERE id = ?")
                .params(now, id).update();
    }

    @Transactional
    public void ingest(JsonNode payload) {
        if (!"whatsapp_business_account".equals(payload.path("object").asText())) {
            return;
        }
        for (JsonNode entry : payload.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                if ("messages".equals(change.path("field").asText())) {
                    ingestMessages(change.path("value"));
                }
            }
        }
    }

    private void ingestMessages(JsonNode value) {
        if (value.path("messages").isEmpty()) {
            return;
        }
        String phoneId = value.path("metadata").path("phone_number_id").asText("");
        db.sql("SELECT store_id FROM whatsapp_store_config WHERE phone_number_id = ?")
                .param(phoneId).query(Long.class).optional().ifPresent(storeId -> {
                    for (JsonNode message : value.path("messages")) {
                        ingestMessage(storeId, message);
                    }
                });
    }

    private void ingestMessage(long storeId, JsonNode message) {
        String contact = message.path("from").asText("");
        String metaId = message.path("id").asText("");
        long sentAt = message.path("timestamp").asLong(0);
        if (contact.isBlank() || contact.length() > 128 || metaId.isBlank()
                || metaId.getBytes(StandardCharsets.UTF_8).length > 512 || sentAt <= 0) {
            return;
        }
        String type = message.path("type").asText("desconocido");
        String body = message.path("text").path("body").asText("[" + type + "]");
        db.sql("""
                INSERT INTO whatsapp_conversations (store_id, contact, last_message_at, last_inbound_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (store_id, contact) DO UPDATE SET
                    last_message_at = GREATEST(whatsapp_conversations.last_message_at, EXCLUDED.last_message_at),
                    last_inbound_at = GREATEST(whatsapp_conversations.last_inbound_at, EXCLUDED.last_inbound_at)
                """).params(storeId, contact, sentAt, sentAt).update();
        long id = db.sql("SELECT id FROM whatsapp_conversations WHERE store_id = ? AND contact = ?")
                .params(storeId, contact).query(Long.class).single();
        saveMessage(id, metaId, "IN", body, sentAt);
    }

    private void saveMessage(long id, String metaId, String direction, String body, long sentAt) {
        db.sql("""
                INSERT INTO whatsapp_messages (conversation_id, meta_id, direction, body, sent_at)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT (conversation_id, meta_id) DO NOTHING
                """).params(id, metaId.getBytes(StandardCharsets.UTF_8), direction, body, sentAt).update();
    }

    public void createCase(long storeId, long conversationId, String kind, String title, String details) {
        conversation(storeId, conversationId);
        if (!Set.of("QUOTE", "SUPPORT").contains(kind)) {
            throw new BusinessException("Tipo de expediente inválido");
        }
        db.sql("""
                INSERT INTO whatsapp_cases (conversation_id, kind, title, details, status)
                VALUES (?, ?, ?, ?, 'OPEN')
                """).params(conversationId, kind, title, details).update();
    }

    @Transactional
    public void updateCase(long storeId, long conversationId, long caseId, String title,
                           String details, String status, BigDecimal amount) {
        conversation(storeId, conversationId);
        String kind = db.sql("SELECT kind FROM whatsapp_cases WHERE id = ? AND conversation_id = ? FOR UPDATE")
                .params(caseId, conversationId).query(String.class).optional()
                .orElseThrow(() -> new ResourceNotFoundException("Expediente no encontrado"));
        Set<String> allowed = "QUOTE".equals(kind)
                ? Set.of("OPEN", "READY", "SENT", "ACCEPTED", "REJECTED")
                : Set.of("OPEN", "IN_PROGRESS", "RESOLVED");
        if (!allowed.contains(status) || (amount != null && !"QUOTE".equals(kind))) {
            throw new BusinessException("Estado o importe inválido para este expediente");
        }
        db.sql("""
                UPDATE whatsapp_cases SET title = :title, details = :details, status = :status, amount = :amount
                WHERE id = :id AND conversation_id = :conversation
                """).param("title", title).param("details", details).param("status", status)
                .param("amount", amount, java.sql.Types.DECIMAL).param("id", caseId)
                .param("conversation", conversationId).update();
    }

    private String phoneId(long storeId) {
        return db.sql("SELECT phone_number_id FROM whatsapp_store_config WHERE store_id = ?")
                .param(storeId).query(String.class).optional().orElse(null);
    }

    private Conversation conversation(long storeId, long id) {
        access.assertCanManageStore(storeId);
        return db.sql("""
                SELECT id, contact, last_message_at, last_inbound_at FROM whatsapp_conversations
                WHERE store_id = ? AND id = ?
                """).params(storeId, id).query(Conversation.class).optional()
                .orElseThrow(() -> new ResourceNotFoundException("Conversación no encontrada"));
    }
}
