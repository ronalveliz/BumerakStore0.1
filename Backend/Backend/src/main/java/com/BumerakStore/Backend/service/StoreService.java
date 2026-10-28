package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import com.BumerakStore.Backend.dto.request.StoreRequest;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.StoreMapper;
import com.BumerakStore.Backend.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;
    private final StoreAccessService accessService;
    private final StoreMapper storeMapper;

    /**
     * Un usuario solicita abrir una nueva tienda.
     * Se crea en estado PENDING_APPROVAL.
     */
    @Transactional
    public StoreResponse requestStore(StoreRequest request) {
        User currentUser = accessService.getCurrentUser();

        Store store = Store.builder()
                .name(request.name())
                .description(request.description())
                .imageUrl(request.imageUrl())
                .owner(currentUser)
                .status(StoreStatus.PENDING_APPROVAL)
                .build();

        return storeMapper.toResponse(storeRepository.save(store));
    }

    /**
     * Obtiene las tiendas que pertenecen al usuario logueado.
     */
    public List<StoreResponse> getMyStores() {
        User currentUser = accessService.getCurrentUser();
        return storeRepository.findByOwnerId(currentUser.getId())
                .stream()
                .map(storeMapper::toResponse)
                .toList();
    }

    /**
     * (ADMIN) Obtiene todas las tiendas que están esperando aprobación.
     */
    public List<StoreResponse> getPendingStores() {
        return storeRepository.findByStatus(StoreStatus.PENDING_APPROVAL)
                .stream()
                .map(storeMapper::toResponse)
                .toList();
    }

    /**
     * (ADMIN) Aprueba una tienda para que pase a estar activa.
     */
    @Transactional
    public StoreResponse approveStore(Long storeId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada"));

        store.setStatus(StoreStatus.ACTIVE);
        return storeMapper.toResponse(storeRepository.save(store));
    }
}