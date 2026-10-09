package com.dalchini.cart.service;

import com.dalchini.cart.dto.CartItemRequest;
import com.dalchini.cart.dto.CartResponse;

public interface CartService {
    CartResponse getCart();
    CartResponse addItem(CartItemRequest request);
    CartResponse updateItemQuantity(Long itemId, int quantity);
    CartResponse removeItem(Long itemId);
    CartResponse clearCart();
}
