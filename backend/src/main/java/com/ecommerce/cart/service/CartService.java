package com.ecommerce.cart.service;

import com.ecommerce.cart.dto.AddCartItemRequest;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.UpdateCartItemRequest;

public interface CartService {
    CartResponse getCart(String email);

    CartResponse addItem(String email, AddCartItemRequest request);

    CartResponse updateItem(String email, Long itemId, UpdateCartItemRequest request);

    void removeItem(String email, Long itemId);

    void clear(String email);
}
