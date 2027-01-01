package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.Store;
import com.BumerakStore.Backend.domain.entity.User;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import com.BumerakStore.Backend.dto.request.StoreRequest;
import com.BumerakStore.Backend.dto.request.StoreSettingsRequest;
import com.BumerakStore.Backend.dto.response.StoreResponse;
import com.BumerakStore.Backend.dto.response.StoreSettingsResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ForbiddenException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.StoreMapper;
import com.BumerakStore.Backend.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;
    private final StoreAccessService accessService;
    private final StoreMapper storeMapper;
    private final StoreGmailService gmail;

    /**
     * Un usuario solicita abrir una nueva tienda.
     * Se crea en estado PENDING_APPROVAL.
     */
    @Transactional
    public StoreResponse requestStore(StoreRequest request) {
        User currentUser = accessService.getCurrentUser();
        if (!Locale.getISOCountries(Locale.IsoCountryCode.PART1_ALPHA2).contains(request.countryCode())) {
            throw new BusinessException("Introduce un código de país ISO 3166-1 válido.");
        }
        try {
            Currency.getInstance(request.currencyCode());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Introduce un código de moneda ISO 4217 válido.");
        }
        Currency localCurrency = Currency.getInstance(Locale.of("", request.countryCode()));
        if (localCurrency == null || !localCurrency.getCurrencyCode().equals(request.currencyCode())) {
            throw new BusinessException("La moneda debe corresponder al país de la tienda.");
        }

        Store store = Store.builder()
                .name(request.name())
                .description(request.description())
                .imageUrl(request.imageUrl())
                .countryCode(request.countryCode())
                .currencyCode(request.currencyCode())
                .whatsappNumber(normalizeWhatsapp(request.whatsappNumber()))
                .contactEmail(optionalValue(request.contactEmail()))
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
     * (ADMIN) Obtiene todas las tiendas que estÃ¡n esperando aprobaciÃ³n.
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

    /**
     * Obtiene la informaciÃ³n pÃºblica de una tienda por su ID.
     * Ãštil para mostrar el nombre de la tienda en el catÃ¡logo.
     */
    public StoreResponse getStoreById(Long id) {
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada con ID: " + id));
        return storeMapper.toResponse(store);
    }
    /**
     * (ADMIN) Obtiene TODAS las tiendas del sistema, independientemente de su estado.
     * Solo el Administrador puede llamar a este mÃ©todo.
     */
    public List<StoreResponse> getAllStoresForAdmin() {
        return storeRepository.findAll()
                .stream()
                .map(storeMapper::toResponse)
                .toList();
    }

    @Transactional
    public StoreResponse updateStore(Long id, StoreRequest request) {
        Store store = storeRepository.findById(id).orElseThrow();
        applyStoreDetails(store, request);
        return storeMapper.toResponse(storeRepository.save(store));
    }

    @Transactional(readOnly = true)
    public StoreSettingsResponse getSettings(Long id) {
        return settings(ownedStore(id));
    }

    @Transactional
    public StoreSettingsResponse updateSettings(Long id, StoreSettingsRequest request) {
        Store store = ownedStore(id);
        String bank = optionalValue(request.bankName());
        String holder = optionalValue(request.accountHolder());
        String account = optionalValue(request.accountNumber());
        boolean hasBankDetails = bank != null || holder != null || account != null;
        if (hasBankDetails && (bank == null || holder == null || account == null)) {
            throw new BusinessException("Para guardar una cuenta bancaria, completa el banco, el titular y el número");
        }
        String yape = optionalValue(request.yapeNumber());
        applyStoreDetails(store, request.store());
        if (request.coverUrl() != null) store.setCoverUrl(optionalValue(request.coverUrl()));
        if (request.seoTitle() != null) store.setSeoTitle(optionalValue(request.seoTitle()));
        if (request.seoDescription() != null) store.setSeoDescription(optionalValue(request.seoDescription()));
        store.setPayoutBankName(bank);
        store.setPayoutAccountHolder(holder);
        store.setPayoutAccountNumber(account);
        store.setPayoutYapeNumber(yape == null ? null : yape.replaceFirst("^\\+51", ""));
        store.setShowBankToBuyer(request.showBankToBuyer() && bank != null);
        store.setShowYapeToBuyer(request.showYapeToBuyer() && yape != null);
        return settings(store);
    }

    @Transactional(readOnly = true)
    public StoreResponse publicPage(String slug) {
        Store store = storeRepository.findBySlugAndStatus(slug, StoreStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada"));
        return storeMapper.toResponse(store);
    }

    private Store ownedStore(Long id) {
        Store store = accessService.getStore(id);
        if (!accessService.isOwner(accessService.getCurrentUser(), store)) {
            throw new ForbiddenException("Solo el propietario puede gestionar los datos de cobro de la tienda");
        }
        return store;
    }

    private StoreSettingsResponse settings(Store store) {
        return new StoreSettingsResponse(storeMapper.toResponse(store), store.getContactEmail(), store.getPayoutBankName(),
                store.getPayoutAccountHolder(), store.getPayoutAccountNumber(), store.getPayoutYapeNumber(),
                store.isShowBankToBuyer(), store.isShowYapeToBuyer());
    }

    private String optionalValue(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private void applyStoreDetails(Store store, StoreRequest request) {
        store.setName(request.name());
        store.setDescription(request.description());
        store.setImageUrl(request.imageUrl());
        store.setWhatsappNumber(normalizeWhatsapp(request.whatsappNumber()));
        if (request.contactEmail() != null) {
            String email = optionalValue(request.contactEmail());
            if (!Objects.equals(store.getContactEmail(), email)) {
                store.setContactEmail(email);
                storeRepository.flush();
                gmail.clear(store.getId());
            }
        }
    }


    @Transactional
    public StoreResponse updateWhatsapp(Long id, String number) {
        accessService.assertOwnerOrAdmin(id);
        Store store = accessService.getStore(id);
        store.setWhatsappNumber(normalizeWhatsapp(number));
        return storeMapper.toResponse(storeRepository.save(store));
    }

    private String normalizeWhatsapp(String number) {
        return number == null || number.isEmpty() ? null : number.replace("+", "");
    }
}
