package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.StoreRequest;
import com.BumerakStore.Backend.dto.request.StoreGmailRequest;
import com.BumerakStore.Backend.dto.request.StoreSettingsRequest;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.dto.response.StoreSaleResponse;
import com.BumerakStore.Backend.dto.response.StoreSettingsResponse;
import com.BumerakStore.Backend.service.StoreAccessService;
import com.BumerakStore.Backend.service.StoreService;
import com.BumerakStore.Backend.service.StoreGmailService;
import com.BumerakStore.Backend.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;
    private final StoreAccessService accessService;
    private final OrderService orderService;
    private final StoreGmailService gmail;

    @GetMapping("/{id}/settings/gmail")
    public ResponseEntity<StoreGmailService.Connection> getGmail(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(gmail.status(id));
    }

    @PutMapping("/{id}/settings/gmail")
    public ResponseEntity<StoreGmailService.Connection> connectGmail(
            @PathVariable Long id, @Valid @RequestBody StoreGmailRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(gmail.connect(id, request.appPassword()));
    }

    @DeleteMapping("/{id}/settings/gmail")
    public ResponseEntity<Void> disconnectGmail(@PathVariable Long id) {
        gmail.disconnect(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/sales")
    public ResponseEntity<List<StoreSaleResponse>> getSales(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(orderService.getStoreSales(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreResponse> getStoreById(@PathVariable Long id) {
        return ResponseEntity.ok(storeService.getStoreById(id));
    }

    /** Cualquier usuario autenticado puede solicitar abrir una tienda. */
    @PostMapping("/request")
    public ResponseEntity<StoreResponse> requestStore(
            @Validated(StoreRequest.Creation.class) @RequestBody StoreRequest request) {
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


    @PatchMapping("/{id}/whatsapp")
    public ResponseEntity<StoreResponse> updateWhatsapp(
            @PathVariable Long id,
            @Valid @RequestBody com.BumerakStore.Backend.dto.request.StoreWhatsappRequest request) {
        return ResponseEntity.ok(storeService.updateWhatsapp(id, request.whatsappNumber()));
    }

    @GetMapping("/{id}/settings")
    public ResponseEntity<StoreSettingsResponse> getSettings(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(storeService.getSettings(id));
    }

    @PutMapping("/{id}/settings")
    public ResponseEntity<StoreSettingsResponse> updateSettings(
            @PathVariable Long id, @Valid @RequestBody StoreSettingsRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(storeService.updateSettings(id, request));
    }
}
