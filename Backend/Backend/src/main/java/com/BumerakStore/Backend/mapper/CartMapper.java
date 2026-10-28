package com.BumerakStore.Backend.mapper;

import com.BumerakStore.Backend.domain.entity.CartItem;
import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.dto.response.CartResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CartMapper {

    public CartResponse toResponse(ShoppingCart cart) {
        if (cart == null) return null;

        List<CartResponse.CartItemResponse> items = cart.getItems().stream().map(item -> {
            BigDecimal subtotal = item.getProduct().getPrecio().multiply(BigDecimal.valueOf(item.getCantidad()));
            return new CartResponse.CartItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getPrecio(),
                    item.getCantidad(),
                    subtotal
            );
        }).toList();

        BigDecimal total = items.stream()
                .map(CartResponse.CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Long storeId = cart.getItems().isEmpty() ? null : cart.getItems().get(0).getProduct().getStore().getId();

        return new CartResponse(cart.getId(), storeId, items, total);
    }
}