package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.mapper.ProductMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final StoreAccessService accessService;
    private final FileService fileService;

    /**
     * Crea un producto. Valida que el usuario sea el dueño o empleado de la tienda.
     */
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        // 1. Validar acceso (lanza excepción si no es dueño/empleado/admin)
        accessService.assertCanManageStore(request.storeId());

        // 2. Obtener la tienda
        Store store = accessService.getStore(request.storeId());

        // 3. Crear el producto
        Product product = Product.builder()
                .name(request.name())
                .description(request.description())
                .precio(request.precio())
                .stock(request.stock())
                .disponible(true)
                .store(store)
                .build();

        return productMapper.toResponse(productRepository.save(product));
    }

    /**
     * Obtiene los productos de una tienda específica.
     */
    public List<ProductResponse> getProductsByStore(Long storeId) {
        return productRepository.findByStoreId(storeId)
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    /**
     * Obtiene todo el catálogo de productos disponibles en el marketplace.
     */
    public List<ProductResponse> getAllAvailableProducts() {
        // Usamos el repositorio para buscar todos. En el futuro filtraremos por stock.
        return productRepository.findAll()
                .stream()
                .filter(Product::isDisponible)
                .map(productMapper::toResponse)
                .toList();
    }
    @Transactional
    public ProductResponse createProductWithImage(ProductRequest request, org.springframework.web.multipart.MultipartFile file, String imageUrl) {
        accessService.assertCanManageStore(request.storeId());
        Store store = accessService.getStore(request.storeId());

        String finalImageUrl = null;

        if (file != null && !file.isEmpty()) {
            // Usamos el fileService nuevo
            String fileName = fileService.store(file);
            // Guardamos la ruta con /files/
            finalImageUrl = "/files/" + fileName;
        } else if (imageUrl != null && !imageUrl.isBlank()) {
            finalImageUrl = imageUrl;
        }

        Product product = Product.builder()
                // ...
                .imageUrl(finalImageUrl) // <-- Se guardará como /files/xxx.jpg
                .store(store)
                .build();

        return productMapper.toResponse(productRepository.save(product));
    }
    
}