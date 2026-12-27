package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Order;
import com.BumerakStore.Backend.domain.entity.OrderItem;
import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.OrderMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.BumerakStore.Backend.domain.enums.OrderStatus.*;

class OrderManagementTest {
    private final StoreAccessService access = mock(StoreAccessService.class);
    private final OrderService orders = mock(OrderService.class);
    private final ProductRepository stock = mock(ProductRepository.class);
    private final EntityManager em = mock(EntityManager.class);
    private final PdfService pdf = mock(PdfService.class);
    private final JdbcTemplate db = mock(JdbcTemplate.class, invocation -> {
        if(invocation.getMethod().getName().equals("query")) return new java.util.ArrayList<>();
        return RETURNS_DEFAULTS.answer(invocation);
    });
    private final OrderMapper mapper = mock(OrderMapper.class);
    private final OrderManagement management = new OrderManagement(access,orders,stock,mapper,pdf,em,db);
    private final Order order = new Order();
    private final User buyer = mock(User.class);
    private final Store store = mock(Store.class);

    @BeforeEach void setup() {
        when(access.getCurrentUser()).thenReturn(buyer);
        when(buyer.getId()).thenReturn(7L);
        when(store.getId()).thenReturn(2L);
        order.setId(1L);
        order.setStore(store);
        order.setStatus(PENDING);
        order.setUser(buyer);
        when(em.find(Order.class,1L,LockModeType.PESSIMISTIC_WRITE)).thenReturn(order);
        when(em.find(Order.class,1L)).thenReturn(order);
    }

    @Test void sellerProgressesInOrder() {
        for(var s:List.of(PAID,PREPARING,SHIPPED,COMPLETED)) {
            management.change(1L,2L,new OrderManagement.Change(s,"demo"));
            assertEquals(s,order.getStatus());
        }
        assertTrue(OrderFlow.options(COMPLETED,true,false).isEmpty());
        verifyNoInteractions(stock);
    }

    @Test void cannotSkipPaymentOrConfirmWithoutReference() {
        for(var s:List.of(PAID,PREPARING,SHIPPED,COMPLETED))
            assertThrows(BusinessException.class,()->management.change(1L,2L,new OrderManagement.Change(s," ")));
        assertEquals(PENDING,order.getStatus());
    }

    @Test void cancelRestoresEachQuantityOnce() {
        Product p = mock(Product.class);
        when(p.getId()).thenReturn(4L);
        order.getItems().add(OrderItem.builder().product(p).cantidad(2).build());
        var cancel = new OrderManagement.Change(CANCELLED,null);
        management.change(1L,null,cancel);
        assertThrows(BusinessException.class,()->management.change(1L,2L,cancel));
        verify(stock,times(1)).restoreStock(4L,2);
    }

    @Test void buyerCannotMarkPaid() {
        assertThrows(BusinessException.class,()->management.change(1L,null,new OrderManagement.Change(PAID,"demo")));
    }

    @Test void otherStoreCannotReadPdfOrChangeOrder() {
        assertThrows(ResourceNotFoundException.class,()->management.invoice(1L,3L));
        assertThrows(ResourceNotFoundException.class,()->management.change(1L,3L,new OrderManagement.Change(CANCELLED,null)));
        verify(access,times(2)).assertOwnerOrAdmin(3L);
        verifyNoInteractions(pdf,stock);
    }

    @Test void otherBuyerCannotSeeAddress(){
        User other = mock(User.class);
        when(other.getId()).thenReturn(8L);
        when(access.getCurrentUser()).thenReturn(other);
        assertThrows(ResourceNotFoundException.class,()->management.details(1L,null));
        verifyNoInteractions(db);
    }

    @Test void guestPendingRemainsWithGateway(){
        order.setUser(null);
        assertThrows(BusinessException.class,()->management.change(1L,2L,new OrderManagement.Change(PAID,"demo")));
        assertThrows(BusinessException.class,()->management.change(1L,2L,new OrderManagement.Change(CANCELLED,null)));
    }

    @Test void retryDoesNotPlaceSecondOrder(){
        var key=UUID.randomUUID();
        when(db.queryForList("SELECT order_id FROM order_delivery WHERE buyer_id=? AND request_key=?",Long.class,7L,key.toString()))
                .thenReturn(List.of(1L));
        management.checkout(new OrderManagement.Checkout("PE","Calle 1","123456789",key));
        verify(mapper).toResponse(order);
        verifyNoInteractions(orders,stock);
    }
}
