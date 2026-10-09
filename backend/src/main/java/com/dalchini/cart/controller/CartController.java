package com.dalchini.cart.controller;

import com.dalchini.cart.dto.CartItemRequest;
import com.dalchini.cart.dto.CartResponse;
import com.dalchini.cart.service.CartService;
import com.dalchini.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ApiResponse<CartResponse> getCart() {
        return ApiResponse.success(cartService.getCart());
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(@Valid @RequestBody CartItemRequest request) {
        return ApiResponse.success(cartService.addItem(request), "Item added to cart");
    }

    @PutMapping("/items/{itemId}")
    public ApiResponse<CartResponse> updateItemQuantity(
            @PathVariable Long itemId,
            @RequestParam int quantity) {
        return ApiResponse.success(cartService.updateItemQuantity(itemId, quantity), "Cart updated");
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(@PathVariable Long itemId) {
        return ApiResponse.success(cartService.removeItem(itemId), "Item removed from cart");
    }

    @DeleteMapping
    public ApiResponse<CartResponse> clearCart() {
        return ApiResponse.success(cartService.clearCart(), "Cart cleared");
    }
}
