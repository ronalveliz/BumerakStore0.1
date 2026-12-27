package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.enums.OrderStatus;
import java.util.List;
import static com.BumerakStore.Backend.domain.enums.OrderStatus.*;

public final class OrderFlow {
    private OrderFlow() {}

    public static List<OrderStatus> options(OrderStatus from, boolean seller, boolean guest) {
        if (!seller) return from == PENDING && !guest ? List.of(CANCELLED) : List.of();
        return switch (from) {
            case PENDING -> guest ? List.of() : List.of(PAID, CANCELLED);
            case PAID -> List.of(PREPARING);
            case PREPARING -> List.of(SHIPPED);
            case SHIPPED -> List.of(COMPLETED);
            default -> List.of();
        };
    }
}
