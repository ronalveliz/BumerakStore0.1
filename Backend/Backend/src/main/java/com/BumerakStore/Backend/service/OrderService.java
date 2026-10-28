package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.OrderMapper;
import com.BumerakStore.Backend.repository.OrderRepository;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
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

        // Vaciar el carrito
        cart.getItems().clear();
        cartRepository.save(cart);

        return orderMapper.toResponse(savedOrder);
    }

    public List<OrderResponse> getMyOrders() {
        User user = accessService.getCurrentUser();
        return orderRepository.findByUserId(user.getId())
                .stream().map(orderMapper::toResponse).toList();
    }
}