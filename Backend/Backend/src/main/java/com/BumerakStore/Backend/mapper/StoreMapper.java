package com.BumerakStore.Backend.mapper;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper manual para convertir entre Store y StoreResponse.
 * Usamos un componente de Spring para que se inyecte fácilmente.
 */
@Component
public class StoreMapper {

    public StoreResponse toResponse(Store store) {
        if (store == null) {
            return null;
        }

        return new StoreResponse(
                store.getId(),
                store.getName(),
                store.getDescription(),
                store.getImageUrl(),
                store.getOwner() != null ? store.getOwner().getId() : null,
                store.getStatus() != null ? store.getStatus().name() : null,
                store.getCountryCode(),
                store.getCurrencyCode(),
                store.getWhatsappNumber(), store.getSlug(), store.getCoverUrl(),
                store.getSeoTitle(), store.getSeoDescription()
        );
    }
}
