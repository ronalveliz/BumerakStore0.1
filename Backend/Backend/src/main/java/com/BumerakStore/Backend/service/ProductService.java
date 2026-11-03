package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.mapper.ProductMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.StoreRepository;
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
    private final StoreRepository storeRepository;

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
        // 1. Validar que el nombre no sea nulo (aunque el frontend falle, el backend se protege)
        if (request.name() == null || request.name().trim().isEmpty()) {
            throw new RuntimeException("El nombre del producto es obligatorio");
        }

        accessService.assertCanManageStore(request.storeId());

        // 2. Buscar la tienda. Si no existe, error.
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new RuntimeException("Tienda no encontrada con ID: " + request.storeId()));

        String finalImageUrl = null;
        if (file != null && !file.isEmpty()) {
            String fileName = fileService.store(file);
            finalImageUrl = "/files/" + fileName;
        } else if (imageUrl != null && !imageUrl.isBlank()) {
            finalImageUrl = imageUrl;
        }

        // 3. Construir el producto vinculándolo a la tienda encontrada
        Product product = Product.builder()
                .name(request.name())
                .description(request.description())
                .precio(request.precio())
                .stock(request.stock())
                .disponible(true)
                .imageUrl(finalImageUrl)
                .store(store)
                .build();

        return productMapper.toResponse(productRepository.save(product));
    }
}