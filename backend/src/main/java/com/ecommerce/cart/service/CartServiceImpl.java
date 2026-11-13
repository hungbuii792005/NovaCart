package com.ecommerce.cart.service;

import java.math.BigDecimal;
import java.util.List;

import com.ecommerce.cart.dto.AddCartItemRequest;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.UpdateCartItemRequest;
import com.ecommerce.cart.entity.CartEntity;
import com.ecommerce.cart.entity.CartItemEntity;
import com.ecommerce.cart.repository.CartItemRepository;
import com.ecommerce.cart.repository.CartRepository;
import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.product.entity.ProductEntity;
import com.ecommerce.product.entity.ProductStatus;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.user.entity.UserEntity;
import com.ecommerce.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartServiceImpl implements CartService {
    private static final int MAX_QUANTITY = 1000;

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartServiceImpl(CartRepository cartRepository, CartItemRepository cartItemRepository,
                           ProductRepository productRepository, UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public CartResponse getCart(String email) {
        return toResponse(getOrCreateCart(email));
    }

    @Override
    @Transactional
    public CartResponse addItem(String email, AddCartItemRequest request) {
        CartEntity cart = getOrCreateCart(email);
        ProductEntity product = purchasableProduct(request.productId());
        CartItemEntity item = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> {
                    CartItemEntity newItem = new CartItemEntity();
                    newItem.setCart(cart);
                    newItem.setProduct(product);
                    newItem.setQuantity(0);
                    return newItem;
                });
        int quantity = item.getQuantity() + request.quantity();
        validateQuantity(quantity, product);
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(String email, Long itemId, UpdateCartItemRequest request) {
        CartEntity cart = getOrCreateCart(email);
        CartItemEntity item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("cart.itemNotFound"));
        ProductEntity product = purchasableProduct(item.getProduct().getId());
        validateQuantity(request.quantity(), product);
        item.setQuantity(request.quantity());
        return toResponse(cart);
    }

    @Override
    @Transactional
    public void removeItem(String email, Long itemId) {
        CartEntity cart = getOrCreateCart(email);
        CartItemEntity item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("cart.itemNotFound"));
        cartItemRepository.delete(item);
    }

    @Override
    @Transactional
    public void clear(String email) {
        CartEntity cart = getOrCreateCart(email);
        cartItemRepository.deleteByCartId(cart.getId());
    }

    private CartEntity getOrCreateCart(String email) {
        UserEntity user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("resource.notFound"));
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            CartEntity cart = new CartEntity();
            cart.setUser(user);
            return cartRepository.save(cart);
        });
    }

    private ProductEntity purchasableProduct(Long productId) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound"));
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BusinessException("cart.productNotAvailable");
        }
        return product;
    }

    private void validateQuantity(int quantity, ProductEntity product) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new BusinessException("cart.quantityInvalid");
        }
        if (quantity > product.getStock()) {
            throw new BusinessException("cart.insufficientStock");
        }
    }

    private CartResponse toResponse(CartEntity cart) {
        List<CartResponse.CartItemResponse> items = cartItemRepository.findByCartId(cart.getId()).stream()
                .map(item -> {
                    ProductEntity product = item.getProduct();
                    BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                    return new CartResponse.CartItemResponse(item.getId(), product.getId(), product.getName(), product.getSku(),
                            product.getStatus().name(), product.getPrice(), item.getQuantity(), lineTotal);
                }).toList();
        BigDecimal total = items.stream().map(CartResponse.CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), items, total);
    }
}
