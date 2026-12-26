package com.BumerakStore.Backend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String guestEmail,
        Long storeId,
        String status,
        BigDecimal total,
        String currencyCode,
        String destinationCountryCode,
        LocalDateTime createdAt,
        List<OrderItemResponse> items
) {
    public record OrderItemResponse(
            Long id,
            Long productId,
            String productName,
            Long storeId,
            Integer cantidad,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {}
}
