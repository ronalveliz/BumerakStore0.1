package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.RolName;
import com.BumerakStore.Backend.exception.ForbiddenException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.repository.StoreEmployeeRepository;
import com.BumerakStore.Backend.repository.StoreRepository;
import com.BumerakStore.Backend.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class StoreAccessServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final StoreRepository stores = mock(StoreRepository.class);
    private final StoreEmployeeRepository employees = mock(StoreEmployeeRepository.class);
    private final StoreAccessService access = new StoreAccessService(users, stores, employees);
    private static final String EMAIL = "persona@example.test";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void login(RolName role) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(EMAIL, null, List.of()));
        SecurityContextHolder.setContext(context);
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getRol()).thenReturn(role);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    private void store(long id, long ownerId) {
        Store store = mock(Store.class);
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(ownerId);
        when(store.getOwner()).thenReturn(owner);
        when(store.getId()).thenReturn(id);
        when(stores.findById(id)).thenReturn(Optional.of(store));
    }

    @Test
    void rejectsMissingUnauthenticatedAnonymousAndBlankIdentitiesBeforeLookup() {
        SecurityContextHolder.clearContext();
        var context = SecurityContextHolder.getContext();
        assertThrows(ForbiddenException.class, access::getCurrentUser);
        context.setAuthentication(UsernamePasswordAuthenticationToken.unauthenticated(EMAIL, null));
        assertThrows(ForbiddenException.class, access::getCurrentUser);
        context.setAuthentication(new AnonymousAuthenticationToken("test", "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertThrows(ForbiddenException.class, access::getCurrentUser);
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(" ", null, List.of()));
        assertThrows(ForbiddenException.class, access::getCurrentUser);
        verifyNoInteractions(users, stores, employees);
    }

    @Test
    void ownerManagesOnlyOwnStore() {
        login(RolName.TIENDA);
        store(10L, 1L);
        store(20L, 2L);
        access.assertOwnerOrAdmin(10L);
        access.assertCanManageStore(10L);
        assertThrows(ForbiddenException.class, () -> access.assertOwnerOrAdmin(20L));
        assertThrows(ForbiddenException.class, () -> access.assertCanManageStore(20L));
    }

    @Test
    void employeeManagesProductsOnlyInAssignedStore() {
        login(RolName.EMPLEADO);
        store(10L, 2L);
        store(20L, 3L);
        when(employees.existsByStoreIdAndUserId(10L, 1L)).thenReturn(true);
        access.assertCanManageStore(10L);
        assertThrows(ForbiddenException.class, () -> access.assertOwnerOrAdmin(10L));
        assertThrows(ForbiddenException.class, () -> access.assertCanManageStore(20L));
    }

    @Test
    void buyerHasNoManagementRights() {
        login(RolName.USER);
        store(10L, 2L);
        assertThrows(ForbiddenException.class, () -> access.assertOwnerOrAdmin(10L));
        assertThrows(ForbiddenException.class, () -> access.assertCanManageStore(10L));
    }

    @Test
    void superAdminCanManageOtherStores() {
        login(RolName.SUPERADMIN);
        store(10L, 2L);
        access.assertOwnerOrAdmin(10L);
        access.assertCanManageStore(10L);
    }

    @Test
    void adminCanManageExistingStoresOnly() {
        login(RolName.ADMIN);
        store(10L, 2L);
        access.assertOwnerOrAdmin(10L);
        access.assertCanManageStore(10L);
        assertThrows(ResourceNotFoundException.class, () -> access.assertOwnerOrAdmin(20L));
    }
}
