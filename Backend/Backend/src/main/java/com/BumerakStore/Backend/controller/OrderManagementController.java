package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.service.OrderManagement;
import com.BumerakStore.Backend.service.OrderManagement.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders/{id}")
public class OrderManagementController {
    private final OrderManagement management;

    @GetMapping("/details")
    public ResponseEntity<Details> details(@PathVariable Long id, @RequestParam(required=false) Long storeId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(management.details(id,storeId));
    }

    @PostMapping("/status")
    public Details change(@PathVariable Long id, @RequestParam(required=false) Long storeId,
                          @Valid @RequestBody Change body) {
        return management.change(id,storeId,body);
    }

    @GetMapping("/proforma")
    public ResponseEntity<byte[]> invoice(@PathVariable Long id, @RequestParam(required=false) Long storeId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=proforma-"+id+".pdf")
                .body(management.invoice(id,storeId));
    }
}
