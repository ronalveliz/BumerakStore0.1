package com.BumerakStore.Backend.controller;

import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.dto.response.ProductResponse;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.dto.response.UserResponse;
import com.BumerakStore.Backend.mapper.ProductMapper;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import com.BumerakStore.Backend.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.BumerakStore.Backend.domain.enums.RolName;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final StoreService storeService;
    private final UserRepository userRepository;       // <-- AÑADIDO
    private final ProductRepository productRepository; // <-- AÑADIDO
    private final ProductMapper productMapper;         // <-- AÑADIDO

    /**
     * Obtiene TODAS las tiendas del sistema.
     */
    @GetMapping("/stores")
    public ResponseEntity<List<StoreResponse>> getAllStores() {
        return ResponseEntity.ok(storeService.getAllStoresForAdmin());
    }

    /**
     * Obtiene TODOS los usuarios del sistema.
     */
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = userRepository.findAll().stream()
                .map(user -> new UserResponse(user.getId(), user.getEmail(), user.getNombre(), user.getRol().name()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    /**
     * Obtiene TODOS los productos del sistema.
     */
    @GetMapping("/products")
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productRepository.findAll().stream()
                .map(productMapper::toResponse)
                .collect(Collectors.toList()));
    }

    private static RolName actor(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> "ROLE_SUPERADMIN".equals(a.getAuthority()))
                ? RolName.SUPERADMIN : RolName.ADMIN;
    }

    /**
     * Activa o desactiva (banea) un usuario.
     */
    @PutMapping("/users/{id}/toggle-status")
    @Transactional
    public ResponseEntity<String> toggleUserStatus(@PathVariable Long id, Authentication auth) {
        User user = userRepository.lockForRoleChange(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        if (!actor(auth).canManage(user.getRol())) return ResponseEntity.status(403).build();
        userRepository.cancelRecovery(id);
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
        return ResponseEntity.ok("Estado del usuario actualizado");
    }

    @PutMapping("/users/{id}/role")
    @Transactional
    public ResponseEntity<?> updateUserRole(@PathVariable Long id, @RequestParam String role, Authentication auth) {
        User user = userRepository.lockForRoleChange(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        try {
            RolName next = RolName.valueOf(role.toUpperCase(java.util.Locale.ROOT));
            if (!actor(auth).canAssign(user.getRol(), next)) return ResponseEntity.status(403).build();
            userRepository.cancelRecovery(id);
            user.setRol(next);
            userRepository.save(user);
            return ResponseEntity.ok(java.util.Map.of("message", "Rol actualizado correctamente"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", "Rol no válido"));
        }
    }
}