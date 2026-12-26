package com.BumerakStore.Backend.mapper;

import com.BumerakStore.Backend.domain.entity.CartItem;
import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import com.BumerakStore.Backend.domain.entity.Store;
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
                    item.getProduct().getImageUrl(),
                    item.getProduct().getPrecio(),
                    item.getCantidad(),
                    subtotal
            );
        }).toList();

        BigDecimal total = items.stream()
                .map(CartResponse.CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Store store = cart.getItems().isEmpty() ? null : cart.getItems().getFirst().getProduct().getStore();
        return new CartResponse(cart.getId(), store == null ? null : store.getId(),
                store == null ? null : store.getCurrencyCode(), items, total);
    }
}
