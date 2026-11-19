package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    // Para ver los productos de una tienda específica
    List<Product> findByStoreId(Long storeId);

    @Modifying
    @Query("update Product p set p.stock = p.stock - :quantity, p.version = coalesce(p.version, 0) + 1 where p.id = :id and p.stock >= :quantity")
    int reserveStock(@Param("id") Long id, @Param("quantity") int quantity);

    @Modifying
    @Query("update Product p set p.stock = p.stock + :quantity, p.version = coalesce(p.version, 0) + 1 where p.id = :id")
    void restoreStock(@Param("id") Long id, @Param("quantity") int quantity);
}