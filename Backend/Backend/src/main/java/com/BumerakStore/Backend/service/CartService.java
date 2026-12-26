package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.dto.request.AddCartItemRequest;
import com.BumerakStore.Backend.dto.request.GuestProformaRequest;
import com.BumerakStore.Backend.domain.enums.StoreStatus;
import com.BumerakStore.Backend.dto.response.CartResponse;
import com.BumerakStore.Backend.exception.BusinessException;
import com.BumerakStore.Backend.exception.ResourceNotFoundException;
import com.BumerakStore.Backend.mapper.CartMapper;
import com.BumerakStore.Backend.repository.CartItemRepository;
import com.BumerakStore.Backend.repository.ProductRepository;
import com.BumerakStore.Backend.repository.ShoppingCartRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartService {
    public record Proforma(String email, Long storeId, String storeEmail, byte[] pdf) {}

    private final ShoppingCartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final StoreAccessService accessService;
    private final CartMapper cartMapper;
    private final PdfService pdfService;

    @Transactional(readOnly = true)
    public Proforma createProforma() {
        User user = accessService.getCurrentUser();
        ShoppingCart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));
        if (cart.getItems().isEmpty()) {
            throw new BusinessException("Añade productos al carrito antes de enviar la proforma.");
        }
        Store store = cart.getItems().getFirst().getProduct().getStore();
        List<OrderItem> items = cart.getItems().stream().map(item -> {
            Product product = item.getProduct();
            if (!store.getId().equals(product.getStore().getId())
                    || !store.getCurrencyCode().equals(product.getCurrencyCode())) {
                throw new BusinessException("La proforma requiere productos de la misma tienda y moneda.");
            }
            return proformaItem(product, item.getCantidad());
        }).toList();
        Order preview = proformaPreview(store, items);
        preview.setUser(user);
        return new Proforma(user.getEmail(), store.getId(), store.getContactEmail(), pdfService.generateInvoice(preview));
    }

    @Transactional(readOnly = true)
    public List<Proforma> createGuestProformas(GuestProformaRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (GuestProformaRequest.Item item : request.items()) {
            if (quantities.putIfAbsent(item.productId(), item.cantidad()) != null) {
                throw new BusinessException("Envía una sola cantidad por producto.");
            }
        }
        List<Product> products = productRepository.findAllById(quantities.keySet());
        if (products.size() != quantities.size()) {
            throw new ResourceNotFoundException("Algún producto del carrito ya no existe.");
        }
        Map<Long, List<OrderItem>> byStore = new LinkedHashMap<>();
        for (Product product : products) {
            Store store = product.getStore();
            if (!product.isDisponible() || store.getStatus() != StoreStatus.ACTIVE) {
                throw new BusinessException("Algún producto del carrito ya no está disponible.");
            }
            if (!store.getCurrencyCode().equals(product.getCurrencyCode())) {
                throw new BusinessException("La moneda de un producto no coincide con la de su tienda.");
            }
            byStore.computeIfAbsent(store.getId(), id -> new ArrayList<>())
                    .add(proformaItem(product, quantities.get(product.getId())));
        }
        if (byStore.size() > 5) {
            throw new BusinessException("Solicita la proforma de un máximo de cinco tiendas por envío.");
        }
        return byStore.values().stream().map(items -> {
            Order preview = proformaPreview(items.getFirst().getProduct().getStore(), items);
            preview.setGuestEmail(request.email());
            Store store = preview.getStore();
            return new Proforma(request.email(), store.getId(), store.getContactEmail(), pdfService.generateInvoice(preview));
        }).toList();
    }

    private OrderItem proformaItem(Product product, int quantity) {
        return OrderItem.builder().product(product).cantidad(quantity).unitPrice(product.getPrecio())
                .subtotal(product.getPrecio().multiply(BigDecimal.valueOf(quantity))).build();
    }

    private Order proformaPreview(Store store, List<OrderItem> items) {
        BigDecimal total = items.stream().map(OrderItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Order.builder().store(store).items(items).total(total)
                .createdAt(LocalDateTime.now()).currencyCode(store.getCurrencyCode()).build();
    }

    @Transactional(readOnly = true)
    public CartResponse getCart() {
        User user = accessService.getCurrentUser();
        ShoppingCart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));
        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(AddCartItemRequest request) throws BusinessException {
        User user = accessService.getCurrentUser();
        ShoppingCart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));

        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        // Regla de negocio: Un carrito = UNA sola tienda
        if (!cart.getItems().isEmpty()) {
            Long cartStoreId = cart.getItems().get(0).getProduct().getStore().getId();
            Long productStoreId = product.getStore().getId();
            if (!cartStoreId.equals(productStoreId)) {
                throw new BusinessException("Tu carrito ya tiene productos de otra tienda. Vacíalo antes de añadir productos de otra.");
            }
        }

        // Regla de negocio: Verificar stock
        if (product.getStock() < request.cantidad()) {
            throw new BusinessException("No hay suficiente stock de este producto");
        }

        // Si el producto ya está en el carrito, sumamos la cantidad
        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(product.getId()))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setCantidad(item.getCantidad() + request.cantidad());
            cartItemRepository.save(item);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .cantidad(request.cantidad())
                    .build();
            cart.getItems().add(newItem);
            cartItemRepository.save(newItem);
        }

        return cartMapper.toResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(Long productId, Integer cantidad) {
        User user = accessService.getCurrentUser();
        ShoppingCart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado en el carrito"));

        if (cantidad <= 0) {
            cart.getItems().remove(item);
        } else {
            item.setCantidad(cantidad);
        }

        cartRepository.save(cart);
        return cartMapper.toResponse(cart);
    }
}
