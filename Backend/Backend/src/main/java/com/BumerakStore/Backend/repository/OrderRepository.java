package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByGuestCheckoutHashOrderById(String guestCheckoutHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Order> findAllByGuestCheckoutHashOrderById(String guestCheckoutHash);

    // Historial de compras de un cliente
    List<Order> findByUserId(Long userId);

    // Pedidos recibidos por una tienda
    List<Order> findByStoreIdOrderByCreatedAtDescIdDesc(Long storeId);
}
