package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.StoreRequest;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.service.StoreAccessService;
import com.BumerakStore.Backend.service.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;
    private final StoreAccessService accessService;

    @GetMapping("/{id}")
    public ResponseEntity<StoreResponse> getStoreById(@PathVariable Long id) {
        return ResponseEntity.ok(storeService.getStoreById(id));
    }

    /** Cualquier usuario autenticado puede solicitar abrir una tienda. */
    @PostMapping("/request")
    public ResponseEntity<StoreResponse> requestStore(@Valid @RequestBody StoreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(storeService.requestStore(request));
    }

    /** Un usuario ve sus propias tiendas. */
    @GetMapping("/my-stores")
    public ResponseEntity<List<StoreResponse>> getMyStores() {
        return ResponseEntity.ok(storeService.getMyStores());
    }

    /** Solo el ADMIN puede ver las tiendas pendientes de aprobación. */
    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<StoreResponse>> getPendingStores() {
        return ResponseEntity.ok(storeService.getPendingStores());
    }

    /** Solo el ADMIN puede aprobar una tienda. */
    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StoreResponse> approveStore(@PathVariable Long id) {
        return ResponseEntity.ok(storeService.approveStore(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TIENDA')")
    public ResponseEntity<StoreResponse> updateStore(@PathVariable Long id, @Valid @RequestBody StoreRequest request) {
        // Validar que sea el dueño
        accessService.assertOwnerOrAdmin(id);
        return ResponseEntity.ok(storeService.updateStore(id, request));
    }


}