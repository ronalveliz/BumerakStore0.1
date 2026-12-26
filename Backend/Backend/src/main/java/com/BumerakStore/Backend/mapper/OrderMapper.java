package com.BumerakStore.Backend.mapper;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.OrderItem;
import com.BumerakStore.Backend.dto.response.OrderResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {
        if (order == null) return null;

        List<OrderResponse.OrderItemResponse> items = order.getItems().stream().map(item ->
                new OrderResponse.OrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProduct().getName(),
                        item.getStore().getId(),
                        item.getCantidad(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                )
        ).toList();

        return new OrderResponse(
                order.getId(),
                order.getUser() != null ? order.getUser().getId() : null,
                order.getGuestEmail(),
                order.getStore().getId(),
                order.getStatus().name(),
                order.getTotal(),
                order.getCurrencyCode(),
                order.getDestinationCountryCode(),
                order.getCreatedAt(),
                items
        );
    }
}
