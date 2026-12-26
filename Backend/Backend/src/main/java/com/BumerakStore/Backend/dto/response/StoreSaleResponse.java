package com.BumerakStore.Backend.dto.response;

import com.BumerakStore.Backend.domain.enums.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StoreSaleResponse(
        Long id,
        OrderStatus status,
        BigDecimal total,
        String currencyCode,
        LocalDateTime createdAt
) {}
