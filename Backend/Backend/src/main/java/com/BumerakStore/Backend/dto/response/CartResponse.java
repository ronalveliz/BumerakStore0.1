package com.BumerakStore.Backend.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        Long id,
        Long storeId,
        List<CartItemResponse> items,
        BigDecimal total
) {
    public record CartItemResponse(
            Long id,
            Long productId,
            String productName,
            BigDecimal precio,
            Integer cantidad,
            BigDecimal subtotal
    ) {}
}