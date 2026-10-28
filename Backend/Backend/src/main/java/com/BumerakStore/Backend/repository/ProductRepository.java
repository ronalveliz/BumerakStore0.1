package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    // Para ver los productos de una tienda específica
    List<Product> findByStoreId(Long storeId);
}