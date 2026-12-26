package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.exception.ForbiddenException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.repository.StoreEmployeeRepository;
import com.BumerakStore.Backend.repository.StoreRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StoreAccessService {

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final StoreEmployeeRepository employeeRepository;

    /** Obtiene el usuario logueado desde el Token JWT. */
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new ForbiddenException("Usuario no autenticado");
        }
        String email = auth.getName();
        if (email == null || email.isBlank()) {
            throw new ForbiddenException("Usuario no autenticado");
        }
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Usuario no autenticado"));
    }

    /** Busca la tienda o lanza error si no existe. */
    public Store getStore(Long storeId) {
        return storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada"));
    }

    /** Retorna true si es ADMIN. */
    public boolean isAdmin(User user) {
        return user.getRol() == RolName.ADMIN;
    }

    /** Retorna true si es el dueño de la tienda. */
    public boolean isOwner(User user, Store store) {
        return store.getOwner().getId().equals(user.getId());
    }

    /** Retorna true si trabaja como empleado en esa tienda. */
    public boolean worksInStore(User user, Store store) {
        return employeeRepository.existsByStoreIdAndUserId(store.getId(), user.getId());
    }

    /** Bloquea a quien no sea el dueño o admin. */
    public void assertOwnerOrAdmin(Long storeId) {
        User user = getCurrentUser();
        Store store = getStore(storeId);

        if (!isAdmin(user) && !isOwner(user, store)) {
            throw new ForbiddenException("No tienes permiso para gestionar esta tienda");
        }
    }

    /** Bloquea a quien no sea dueño, admin o empleado (ej. para crear productos). */
    public void assertCanManageStore(Long storeId) {
        User user = getCurrentUser();
        Store store = getStore(storeId);

        if (!isAdmin(user) && !isOwner(user, store) && !worksInStore(user, store)) {
            throw new ForbiddenException("No tienes permiso para gestionar los productos de esta tienda");
        }
    }
}
