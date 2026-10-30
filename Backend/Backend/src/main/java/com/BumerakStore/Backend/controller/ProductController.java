package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.ProductRequest;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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

    /**
     * Endpoint para ver los productos de una tienda.
     */
    @GetMapping("/store/{storeId}")
    public ResponseEntity<List<ProductResponse>> getProductsByStore(@PathVariable Long storeId) {
        return ResponseEntity.ok(productService.getProductsByStore(storeId));
    }

    /**
     * Endpoint PROTEGIDO para crear productos (dueños o empleados).
     */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }
    @PostMapping(value = "/upload", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> createProductWithImage(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("precio") java.math.BigDecimal precio,
            @RequestParam("stock") Integer stock,
            @RequestParam("storeId") Long storeId,
            @RequestParam(value = "file", required = false) org.springframework.web.multipart.MultipartFile file,
            @RequestParam(value = "imageUrl", required = false) String imageUrl) {

        com.BumerakStore.Backend.dto.request.ProductRequest request =
                new com.BumerakStore.Backend.dto.request.ProductRequest(name, description, precio, stock, storeId, null);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProductWithImage(request, file, imageUrl));
    }
}