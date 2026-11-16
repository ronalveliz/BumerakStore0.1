package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.dto.request.GuestOrderRequest;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.OrderMapper;
import com.BumerakStore.Backend.repository.OrderRepository;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ShoppingCartRepository cartRepository;
    private final StoreAccessService accessService;
    private final OrderMapper orderMapper;
    private final ProductRepository productRepository;
    private final PdfService pdfService;
    private final EmailService emailService;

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

            if (product.getStock() < cartItem.getCantidad()) {
                throw new BusinessException("Stock insuficiente para el producto: " + product.getName());
            }

            // Descontar stock
            product.setStock(product.getStock() - cartItem.getCantidad());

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
        Store store = accessService.getStore(request.storeId());

        Order order = new Order();
        order.setGuestEmail(request.guestEmail());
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

            if (product.getStock() < itemRequest.cantidad()) {
                throw new BusinessException("Stock insuficiente para: " + product.getName());
            }

            // Descontar stock
            product.setStock(product.getStock() - itemRequest.cantidad());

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
        // Generar PDF y enviar correo
        byte[] pdf = pdfService.generateInvoice(savedOrder);
        String emailTo = savedOrder.getGuestEmail() != null ? savedOrder.getGuestEmail() : savedOrder.getUser().getEmail();
        emailService.sendInvoiceEmail(emailTo, pdf, String.valueOf(savedOrder.getId()));

        return orderMapper.toResponse(savedOrder);

    }

    @Transactional
    public void markOrderAsPaid(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));

        // Verificamos que el pedido no esté ya pagado
        if (order.getStatus() == OrderStatus.PAID) {
            throw new BusinessException("Este pedido ya está pagado");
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