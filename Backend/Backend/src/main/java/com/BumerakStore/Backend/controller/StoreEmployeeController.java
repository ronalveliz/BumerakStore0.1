package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.dto.request.AddEmployeeRequest;
import com.BumerakStore.Backend.service.StoreAccessService;
import com.BumerakStore.Backend.service.StoreEmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stores/{storeId}/employees")
@RequiredArgsConstructor
public class StoreEmployeeController {

    private final StoreEmployeeService employeeService;
    private final StoreAccessService accessService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TIENDA')")
    public ResponseEntity<String> addEmployee(
            @PathVariable Long storeId,
            @Valid @RequestBody AddEmployeeRequest request) {

        employeeService.addEmployee(storeId, request.email(), request.position());
        return ResponseEntity.ok("Empleado añadido correctamente");
    }
}