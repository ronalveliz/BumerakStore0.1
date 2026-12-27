package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import com.BumerakStore.Backend.exception.*;
import com.BumerakStore.Backend.mapper.OrderMapper;
import com.BumerakStore.Backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.util.*;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrderManagement {
    private final StoreAccessService access;
    private final OrderService orders;
    private final ProductRepository products;
    private final OrderMapper mapper;
    private final PdfService pdf;
    private final EntityManager em;
    private final JdbcTemplate db;

    public record Checkout(@NotBlank @Pattern(regexp="[A-Z]{2}") String destinationCountryCode,
                           @NotBlank @Size(max=300) String address,
                           @NotBlank @Pattern(regexp="[+]?[0-9][0-9 ()-]{5,23}[0-9]") String phone,
                           @NotNull UUID requestKey) {}
    public record Change(@NotNull OrderStatus status, @Size(max=100) String reference) {}
    public record Event(String status, LocalDateTime at) {}
    public record Delivery(String address, String phone) {}
    public record Bank(String name, String holder, String number) {}
    public record PaymentOptions(Bank bank, String yape) {}

    static PaymentOptions paymentOptions(Order order, Long sellerView) {
        // Called only after authorized() verifies the buyer of this order.
        if (sellerView != null || order.getUser() == null || order.getStatus() != OrderStatus.PENDING)
            return null;
        Store shop = order.getStore();
        if (shop.getStatus() != com.BumerakStore.Backend.domain.enums.StoreStatus.ACTIVE) return null;
        Bank bank = null;
        if (shop.isShowBankToBuyer() && hasText(shop.getPayoutBankName())
                && hasText(shop.getPayoutAccountHolder()) && hasText(shop.getPayoutAccountNumber())) {
            bank = new Bank(shop.getPayoutBankName(), shop.getPayoutAccountHolder(), shop.getPayoutAccountNumber());
        }
        String yape = shop.isShowYapeToBuyer() && "PE".equals(shop.getCountryCode())
                && "PEN".equals(order.getCurrencyCode()) && hasText(shop.getPayoutYapeNumber())
                ? shop.getPayoutYapeNumber() : null;
        return bank == null && yape == null ? null : new PaymentOptions(bank, yape);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record Details(OrderResponse order, String contact, Delivery delivery,
                          List<Event> events, List<OrderStatus> options, PaymentOptions payment) {}

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public OrderResponse checkout(Checkout form) {
        Long buyer = access.getCurrentUser().getId();
        // Serialize both retries and simultaneous submits with different keys.
        db.queryForObject("SELECT id FROM shopping_carts WHERE user_id=? FOR UPDATE", Long.class, buyer);
        String key = form.requestKey().toString();
        var prior = db.queryForList("SELECT order_id FROM order_delivery WHERE buyer_id=? AND request_key=?",
                Long.class, buyer, key);
        if (!prior.isEmpty()) return mapper.toResponse(authorized(prior.get(0), null, false));
        OrderResponse result = orders.createOrderFromCart(form.destinationCountryCode());
        em.flush();
        db.update("INSERT INTO order_delivery(order_id,buyer_id,request_key,address,phone) VALUES (?,?,?,?,?)",
                result.id(), buyer, key, form.address().strip(), form.phone().strip());
        return result;
    }

    private Order authorized(Long id, Long store, boolean write) {
        User actor = access.getCurrentUser();
        if (store != null) access.assertOwnerOrAdmin(store);
        Order o = write ? em.find(Order.class,id,LockModeType.PESSIMISTIC_WRITE) : em.find(Order.class,id);
        if (o == null || (store != null ? !store.equals(o.getStore().getId())
                : o.getUser() == null || !actor.getId().equals(o.getUser().getId()))) {
            throw new ResourceNotFoundException("Pedido no encontrado");
        }
        return o;
    }

    @Transactional(readOnly=true)
    public Details details(Long id, Long store) {
        return view(authorized(id,store,false),store);
    }

    private Details view(Order o, Long store) {
        var delivery = db.query("SELECT address,phone FROM order_delivery WHERE order_id=?",
                (r,n)->new Delivery(r.getString(1),r.getString(2)),o.getId());
        var events = db.query("SELECT new_status,changed_at FROM order_events WHERE order_id=? ORDER BY id",
                (r,n)->new Event(r.getString(1),r.getObject(2,LocalDateTime.class)),o.getId());
        events.add(0,new Event("CREATED",o.getCreatedAt()));
        return new Details(mapper.toResponse(o),o.getUser()==null?o.getGuestEmail():o.getUser().getEmail(),
                delivery.isEmpty()?null:delivery.get(0),events,
                OrderFlow.options(o.getStatus(),store!=null,o.getUser()==null), paymentOptions(o,store));
    }

    @Transactional(readOnly=true)
    public byte[] invoice(Long id, Long store) {
        return pdf.generateInvoice(authorized(id,store,false));
    }

    @Transactional
    public Details change(Long id, Long store, Change change) {
        Order o = authorized(id,store,true);
        OrderStatus previous = o.getStatus(), next = change.status();
        if (!OrderFlow.options(previous,store!=null,o.getUser()==null).contains(next))
            throw new BusinessException("El estado ya cambió o la operación no está permitida.");
        String ref = null;
        if (next == OrderStatus.PAID) {
            if (change.reference()==null || change.reference().isBlank())
                throw new BusinessException("Indica la referencia del cobro recibido.");
            ref = change.reference().strip();
        }
        if (next == OrderStatus.CANCELLED) {
            o.getItems().stream().sorted(Comparator.comparing(i -> i.getProduct().getId()))
                .forEach(i -> products.restoreStock(i.getProduct().getId(),i.getCantidad()));
        }
        o.setStatus(next);
        db.update("INSERT INTO order_events(order_id,previous_status,new_status,actor_id,payment_ref) VALUES (?,?,?,?,?)",
                id,previous.name(),next.name(),access.getCurrentUser().getId(),ref);
        return view(o,store);
    }
}
