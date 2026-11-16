package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.request.ProductUpdateRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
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

    @Transactional
    public ProductResponse toggleDisponible(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        // Validar que el usuario tiene permiso en la tienda de este producto
        accessService.assertCanManageStore(product.getStore().getId());

        product.setDisponible(!product.isDisponible());
        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        accessService.assertCanManageStore(product.getStore().getId());

        try {
            productRepository.delete(product);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // Si el producto está en un pedido, no lo borramos, solo lo ocultamos
            product.setDisponible(false);
            productRepository.save(product);
            throw new RuntimeException("El producto tiene ventas asociadas, se ha ocultado en lugar de eliminarse.");
        }
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        accessService.assertCanManageStore(product.getStore().getId());

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrecio(request.precio());
        product.setStock(request.stock());

        // Si el DTO tiene el campo imageUrl, actualízalo
        if (request.imageUrl() != null) {
            product.setImageUrl(request.imageUrl());
        }

        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true) // <-- ESTA ES LA CLAVE
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con ID: " + id));

        return productMapper.toResponse(product);
    }

    @Transactional
    public void bulkCreateProducts(List<ProductRequest> requests) {
        for (ProductRequest req : requests) {
            // Validamos que el usuario pueda gestionar esa tienda
            accessService.assertCanManageStore(req.storeId());

            // Buscamos la tienda
            Store store = storeRepository.findById(req.storeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada: " + req.storeId()));

            // Construimos y guardamos el producto
            Product product = Product.builder()
                    .name(req.name())
                    .description(req.description())
                    .precio(req.precio())
                    .stock(req.stock())
                    .disponible(true)
                    .imageUrl(req.imageUrl()) // Si el Excel traía URL de imagen
                    .store(store)
                    .build();

            productRepository.save(product);
        }
    }
}