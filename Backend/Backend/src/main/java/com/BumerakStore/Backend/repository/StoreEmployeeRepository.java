package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.StoreEmployee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoreEmployeeRepository extends JpaRepository<StoreEmployee, Long> {
    // Para saber los empleados de una tienda
    List<StoreEmployee> findByStoreId(Long storeId);

    // Para el control de acceso: saber si un usuario trabaja en una tienda
    boolean existsByStoreIdAndUserId(Long storeId, Long userId);
}