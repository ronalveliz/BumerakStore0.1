package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.ShoppingCart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {
    // El carrito pertenece a un solo usuario
    Optional<ShoppingCart> findByUserId(Long userId);
}