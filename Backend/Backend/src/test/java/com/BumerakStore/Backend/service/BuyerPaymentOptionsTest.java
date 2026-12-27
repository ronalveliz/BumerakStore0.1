package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.OrderStatus;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuyerPaymentOptionsTest {
    private final Store shop = new Store();
    private final Order order = new Order();

    @BeforeEach void setup() {
        shop.setCountryCode("PE");
        shop.setStatus(StoreStatus.ACTIVE);
        shop.setPayoutBankName("Banco de prueba");
        shop.setPayoutAccountHolder("Tienda de prueba");
        shop.setPayoutAccountNumber("0000012345");
        shop.setPayoutYapeNumber("900000000");
        order.setStore(shop);
        order.setUser(new User());
        order.setStatus(OrderStatus.PENDING);
        order.setCurrencyCode("PEN");
    }

    @Test void privateByDefault() {
        assertNull(OrderManagement.paymentOptions(order,null));
    }

    @Test void independentChoices() {
        shop.setShowBankToBuyer(true);
        var bankOnly = OrderManagement.paymentOptions(order,null);
        assertEquals("0000012345",bankOnly.bank().number());
        assertNull(bankOnly.yape());
        shop.setShowYapeToBuyer(true);
        assertNotNull(OrderManagement.paymentOptions(order,null).bank());
        shop.setShowBankToBuyer(false);
        var yapeOnly = OrderManagement.paymentOptions(order,null);
        assertNull(yapeOnly.bank());
        assertEquals("900000000",yapeOnly.yape());
    }

    @Test void requireCompleteBankAndPeruvianSolesForYape() {
        shop.setShowBankToBuyer(true);
        shop.setShowYapeToBuyer(true);
        shop.setPayoutAccountHolder(" ");
        order.setCurrencyCode("USD");
        assertNull(OrderManagement.paymentOptions(order,null));
        order.setCurrencyCode("PEN");
        shop.setCountryCode("ES");
        assertNull(OrderManagement.paymentOptions(order,null));
    }

    @Test void excludeSellerGuestsAndInactiveStores() {
        shop.setShowYapeToBuyer(true);
        assertNull(OrderManagement.paymentOptions(order,2L));
        shop.setStatus(StoreStatus.PENDING_APPROVAL);
        assertNull(OrderManagement.paymentOptions(order,null));
        shop.setStatus(StoreStatus.ACTIVE);
        order.setUser(null);
        assertNull(OrderManagement.paymentOptions(order,null));
    }

    @Test void hideWhenNoLongerPending() {
        shop.setShowBankToBuyer(true);
        for (OrderStatus status : OrderStatus.values()) {
            if (status == OrderStatus.PENDING) continue;
            order.setStatus(status);
            assertNull(OrderManagement.paymentOptions(order,null));
        }
    }
}
