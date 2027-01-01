package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Product;
import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.ProductMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final StoreAccessService accessService;
    private final FileService fileService;
    private final Validator validator;

    /**
     * Crea un producto. Valida que el usuario sea el dueño o empleado de la tienda.
     */
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        return createProductWithImage(request, null, request.imageUrl());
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
    public ProductResponse createProductWithImage(ProductRequest request, MultipartFile file, String imageUrl) {
        Store store = validateProductStore(request);

        String finalImageUrl = null;
        if (file != null && !file.isEmpty()) {
            String fileName = fileService.store(file);
            finalImageUrl = "/files/" + fileName;
        } else if (imageUrl != null && !imageUrl.isBlank()) {
            finalImageUrl = imageUrl;
        }

        return productMapper.toResponse(saveNewProduct(request, store, finalImageUrl));
    }

    @Transactional
    public ProductResponse addMissingPhoto(Long id, Long storeId, String name, MultipartFile file) {
        accessService.assertCanManageStore(storeId);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        if (!storeId.equals(product.getStore().getId()) || !name.equals(product.getName())) {
            throw new BusinessException("El producto ha cambiado. Vuelve a cargar la tienda.");
        }
        if (product.getImageUrl() != null && !product.getImageUrl().isBlank()) {
            throw new BusinessException("El producto ya tiene foto. Vuelve a cargar la tienda.");
        }
        if (file.isEmpty()) throw new BusinessException("Falta la imagen.");
        product.setImageUrl("/files/" + fileService.store(file));
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    private Store validateProductStore(ProductRequest request) {
        if (request == null) {
            throw new BusinessException("Faltan los datos del producto.");
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new BusinessException(violation.getPropertyPath() + " " + violation.getMessage());
        }
        accessService.assertCanManageStore(request.storeId());
        return accessService.getStore(request.storeId());
    }

    private Product saveNewProduct(ProductRequest request, Store store, String imageUrl) {
        return productRepository.save(Product.builder()
                .name(request.name())
                .description(request.description())
                .precio(request.precio())
                .currencyCode(store.getCurrencyCode())
                .stock(request.stock())
                .imageUrl(imageUrl)
                .store(store)
                .build());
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
            saveNewProduct(req, validateProductStore(req), req.imageUrl());
        }
    }
}
