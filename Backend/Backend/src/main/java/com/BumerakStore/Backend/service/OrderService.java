package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.dto.request.GuestOrderRequest;
import com.BumerakStore.Backend.dto.request.GuestCheckoutRequest;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.OrderMapper;
import com.BumerakStore.Backend.repository.OrderRepository;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {
    public record GuestCheckout(List<GuestReceipt> orders, String currency) {}
    public record GuestReceipt(Long id, String storeName, BigDecimal total, OrderStatus status) {}

    private final OrderRepository orderRepository;
    private final ShoppingCartRepository cartRepository;
    private final StoreAccessService accessService;
    private final OrderMapper orderMapper;
    private final ProductRepository productRepository;
    private final PdfService pdfService;
    private final EmailService emailService;
    private final DlocalGateway paymentGateway;

    /**
     * Crea un pedido a partir del carrito del usuario logueado.
     */
    @Transactional
    public OrderResponse createOrderFromCart() {
        User user = accessService.getCurrentUser();
        ShoppingCart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));

        if (cart.getItems().isEmpty()) {
            throw new BusinessException("El carrito está vacío");
        }

        // Validar que todos los productos sean de la misma tienda
        Long storeId = cart.getItems().get(0).getProduct().getStore().getId();
        for (CartItem item : cart.getItems()) {
            if (!item.getProduct().getStore().getId().equals(storeId)) {
                throw new BusinessException("Todos los productos deben ser de la misma tienda");
            }
        }

        Store store = accessService.getStore(storeId);
        Order order = new Order();
        order.setUser(user);
        order.setStore(store);
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(LocalDateTime.now());
        order.setItems(new ArrayList<>());

        BigDecimal total = BigDecimal.ZERO;

        // Convertir CartItem a OrderItem y calcular total
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();

            if (productRepository.reserveStock(product.getId(), cartItem.getCantidad()) == 0) {
                throw new BusinessException("Stock insuficiente para el producto: " + product.getName());
            }

            BigDecimal subtotal = product.getPrecio().multiply(BigDecimal.valueOf(cartItem.getCantidad()));
            total = total.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .store(store)
                    .cantidad(cartItem.getCantidad())
                    .unitPrice(product.getPrecio()) // Snapshot del precio
                    .subtotal(subtotal)
                    .build();

            order.getItems().add(orderItem);
        }

        order.setTotal(total);
        Order savedOrder = orderRepository.save(order);
        // Generar PDF y enviar correo
        byte[] pdf = pdfService.generateInvoice(savedOrder);
        String emailTo = savedOrder.getGuestEmail() != null ? savedOrder.getGuestEmail() : savedOrder.getUser().getEmail();
        emailService.sendInvoiceEmail(emailTo, pdf, String.valueOf(savedOrder.getId()));

        // Vaciar el carrito
        cart.getItems().clear();
        cartRepository.save(cart);

        return orderMapper.toResponse(savedOrder);
    }

    /**
     * Procesa un pedido de un invitado (no registrado).
     * No usa el carrito de la BD, sino que recibe los items en el request.
     */
    @Transactional
    public OrderResponse createGuestOrder(GuestOrderRequest request) {
        return orderMapper.toResponse(saveGuestOrder(request, null, "EUR"));
    }

    @Transactional
    public GuestCheckout createGuestCheckout(GuestCheckoutRequest request) {
        String hash = checkoutHash(request.token());
        List<Order> existing = orderRepository.findByGuestCheckoutHashOrderById(hash);
        if (!existing.isEmpty()) {
            return guestReceipt(existing);
        }
        if (paymentGateway.real()) {
            paymentGateway.assertConfigured();
            paymentGateway.callbackUrl();
            paymentGateway.webhookUrl();
            request.orders().forEach(order -> paymentGateway.seller(order.storeId()));
        }
        if (request.orders().stream().map(GuestOrderRequest::storeId).distinct().count() != request.orders().size()) {
            throw new BusinessException("Solo se admite un pedido por tienda");
        }
        List<Order> orders = new ArrayList<>();
        for (GuestOrderRequest order : request.orders()) {
            orders.add(saveGuestOrder(order, hash, paymentGateway.real() ? "PEN" : "EUR"));
        }
        return guestReceipt(orders);
    }

    @Transactional
    public GuestCheckout payGuestCheckout(String token) {
        List<Order> orders = orderRepository.findAllByGuestCheckoutHashOrderById(checkoutHash(token));
        if (orders.isEmpty()) {
            throw new ResourceNotFoundException("Compra de invitado no encontrada");
        }
        for (Order order : orders) {
            if ("PEN".equals(order.getCurrencyCode())) {
                throw new BusinessException("Esta compra requiere confirmación de la pasarela");
            }
            if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.PAID);
            } else if (order.getStatus() != OrderStatus.PAID) {
                throw new BusinessException("La compra ya no admite el pago");
            }
        }
        return guestReceipt(orders);
    }

    private GuestCheckout guestReceipt(List<Order> orders) {
        return new GuestCheckout(orders.stream()
                .map(order -> new GuestReceipt(order.getId(), order.getStore().getName(),
                        order.getTotal(), order.getStatus()))
                .toList(), orders.getFirst().getCurrencyCode());
    }

    static String checkoutHash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Order saveGuestOrder(GuestOrderRequest request, String checkoutHash, String currency) {
        Store store = accessService.getStore(request.storeId());

        Order order = new Order();
        order.setGuestEmail(request.guestEmail());
        order.setGuestCheckoutHash(checkoutHash);
        order.setCurrencyCode(currency);
        order.setStore(store);
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(LocalDateTime.now());
        order.setItems(new ArrayList<>());

        BigDecimal total = BigDecimal.ZERO;

        for (GuestOrderRequest.GuestOrderItem itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + itemRequest.productId()));

            // Validar que el producto sea de la tienda del pedido
            if (!product.getStore().getId().equals(store.getId())) {
                throw new BusinessException("El producto " + product.getName() + " no pertenece a esta tienda");
            }

            if (productRepository.reserveStock(product.getId(), itemRequest.cantidad()) == 0) {
                throw new BusinessException("Stock insuficiente para: " + product.getName());
            }

            BigDecimal subtotal = product.getPrecio().multiply(BigDecimal.valueOf(itemRequest.cantidad()));
            total = total.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .store(store)
                    .cantidad(itemRequest.cantidad())
                    .unitPrice(product.getPrecio()) // Snapshot
                    .subtotal(subtotal)
                    .build();

            order.getItems().add(orderItem);
        }

        order.setTotal(total);
        Order savedOrder = orderRepository.save(order);
        byte[] pdf = pdfService.generateInvoice(savedOrder);
        String orderId = String.valueOf(savedOrder.getId());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendInvoiceEmail(request.guestEmail(), pdf, orderId);
            }
        });
        return savedOrder;
    }

    @Transactional
    public void markOrderAsPaid(Long orderId) {
        Long userId = accessService.getCurrentUser().getId();
        Order order = orderRepository.findById(orderId)
                .filter(candidate -> candidate.getUser() != null && candidate.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));

        // Solo se pueden confirmar pedidos pendientes.
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessException("El pedido no está pendiente de pago");
        }

        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);
    }

    @Transactional(readOnly = true) // <-- AÑADE ESTA LÍNEA
    public List<OrderResponse> getMyOrders() {
        User user = accessService.getCurrentUser();
        return orderRepository.findByUserId(user.getId())
                .stream()
                .map(orderMapper::toResponse)
                .toList();
    }
}
