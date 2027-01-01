package com.BumerakStore.Backend.repository;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoreRepository extends JpaRepository<Store, Long> {
    java.util.Optional<Store> findBySlugAndStatus(String slug, StoreStatus status);

    // Para que un dueño vea sus propias tiendas
    List<Store> findByOwnerId(Long ownerId);

    // Para el panel de administración (ver tiendas pendientes)
    List<Store> findByStatus(StoreStatus status);
}