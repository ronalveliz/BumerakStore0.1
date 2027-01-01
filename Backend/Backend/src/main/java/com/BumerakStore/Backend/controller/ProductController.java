package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.service.ProductService;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /**
     * Endpoint PÚBLICO para ver todo el catálogo.
     * (No necesita Token).
     */
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllAvailableProducts());
    }

    @GetMapping("/store/{storeId}")
    public ResponseEntity<List<ProductResponse>> getProductsByStore(@PathVariable Long storeId) {
        return ResponseEntity.ok(productService.getProductsByStore(storeId));
    }

    // Esta ruta debe ir DESPUÉS de /store/{storeId}
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    /**
     * Endpoint PROTEGIDO para crear productos (dueños o empleados).
     */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> createProductWithImage(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("precio") BigDecimal precio,
            @RequestParam("stock") Integer stock,
            @RequestParam("storeId") Long storeId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "imageUrl", required = false) String imageUrl) {

        ProductRequest request = new ProductRequest(name, description, precio, stock, storeId, null, imageUrl);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProductWithImage(request, file, imageUrl));
    }

    @PostMapping(value = "/{id}/missing-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse addMissingPhoto(@PathVariable Long id, @RequestParam("storeId") Long storeId,
            @RequestParam("name") String name, @RequestParam("file") MultipartFile file) {
        return productService.addMissingPhoto(id, storeId, name, file);
    }

    //importar un excel con los productos
    @PostMapping("/bulk")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> bulkUpload(@RequestBody List<ProductRequest> requests) {
        productService.bulkCreateProducts(requests);
        // Devolvemos un JSON válido:
        return ResponseEntity.ok(java.util.Map.of("message", "Productos importados correctamente"));
    }

    // Cambiar estado (Publicar / Ocultar)
    @PatchMapping("/{id}/toggle-disponible")
    @PreAuthorize("hasAnyRole('ADMIN', 'TIENDA', 'EMPLEADO')")
    public ResponseEntity<ProductResponse> toggleDisponible(@PathVariable Long id) {
        return ResponseEntity.ok(productService.toggleDisponible(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TIENDA', 'EMPLEADO')")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    // Eliminar un producto
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TIENDA')")
    public ResponseEntity<String> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok("Producto eliminado");
    }
}