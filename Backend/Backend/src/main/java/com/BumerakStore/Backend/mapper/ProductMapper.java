package com.BumerakStore.Backend.mapper;

import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductResponse toResponse(Product product) {
        if (product == null) return null;

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getImageUrl(),
                product.getPrecio(),
                product.getCurrencyCode(),
                product.getStock(),
                product.isDisponible(),
                product.getStore() != null ? product.getStore().getId() : null,
                product.getCategory() != null ? product.getCategory().getId() : null
        );
    }
}
