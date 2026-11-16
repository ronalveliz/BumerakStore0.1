package com.BumerakStore.Backend.service;

import com.BumerakStore.Backend.domain.entity.*;
import com.BumerakStore.Backend.dto.request.AddCartItemRequest;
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

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final ShoppingCartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final StoreAccessService accessService;
    private final CartMapper cartMapper;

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