package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    // Historial de compras de un cliente
    List<Order> findByUserId(Long userId);

    // Pedidos recibidos por una tienda
    List<Order> findByStoreId(Long storeId);
}