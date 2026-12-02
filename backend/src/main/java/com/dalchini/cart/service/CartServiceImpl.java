package com.dalchini.cart.service;

import com.dalchini.cart.dto.CartItemRequest;
import com.dalchini.cart.dto.CartItemResponse;
import com.dalchini.cart.dto.CartResponse;
import com.dalchini.cart.entity.Cart;
import com.dalchini.cart.entity.CartItem;
import com.dalchini.cart.entity.CartItemAddon;
import com.dalchini.cart.repository.CartItemRepository;
import com.dalchini.cart.repository.CartRepository;
import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.common.util.MoneyUtil;
import com.dalchini.food.dto.FoodAddonResponse;
import com.dalchini.food.dto.FoodVariantResponse;
import com.dalchini.food.entity.Food;
import com.dalchini.food.entity.FoodAddon;
import com.dalchini.food.entity.FoodVariant;
import com.dalchini.food.repository.FoodAddonRepository;
import com.dalchini.food.repository.FoodRepository;
import com.dalchini.food.repository.FoodVariantRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.security.SecurityUser;
import com.dalchini.user.entity.User;
import com.dalchini.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private static final int MAX_ITEM_QUANTITY = 20;
    private static final int MAX_TOTAL_CART_ITEMS = 50;

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final FoodRepository foodRepository;
    private final FoodVariantRepository foodVariantRepository;
    private final FoodAddonRepository foodAddonRepository;
    private final RestaurantRepository restaurantRepository;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart() {
        return mapToResponse(getOrCreateCart());
    }

    @Override
    @Transactional
    public CartResponse addItem(CartItemRequest request) {
        if (request.getQuantity() <= 0) {
            throw new BadRequestException("Quantity must be at least 1");
        }
        String sanitizedInstructions = com.dalchini.common.util.SanitizationUtil.sanitizeText(request.getSpecialInstructions());
        Cart cart = getOrCreateCart();
        
        Food food = foodRepository.findById(request.getFoodId())
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        if (!food.isActive() || !food.isAvailable()) {
            throw new BadRequestException("This food item is currently unavailable");
        }
        if (cart.getRestaurant() != null && food.getRestaurant() != null
                && !cart.getRestaurant().getId().equals(food.getRestaurant().getId())) {
            throw new BadRequestException("Cannot mix items from different restaurants in the same cart");
        }

        FoodVariant variant = null;
        if (request.getVariantId() != null) {
            variant = foodVariantRepository.findById(request.getVariantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
            if (!variant.getFood().getId().equals(food.getId())) {
                throw new BadRequestException("Variant does not belong to this food");
            }
            if (!variant.isAvailable() || !variant.isActive()) {
                throw new BadRequestException("This variant is currently unavailable");
            }
        }

        List<FoodAddon> addons = new ArrayList<>();
        if (request.getAddonIds() != null && !request.getAddonIds().isEmpty()) {
            for (Long addonId : request.getAddonIds()) {
                FoodAddon addon = foodAddonRepository.findById(addonId)
                        .orElseThrow(() -> new ResourceNotFoundException("Addon not found"));
                if (!addon.getFood().getId().equals(food.getId())) {
                    throw new BadRequestException("Addon does not belong to this food");
                }
                if (!addon.isAvailable() || !addon.isActive()) {
                    throw new BadRequestException("One of the addons is currently unavailable");
                }
                addons.add(addon);
            }
        }

        final FoodVariant finalVariant = variant;

        // Check if identical item already exists in cart
        Optional<CartItem> existingItemOpt = cart.getItems().stream()
                .filter(item -> item.getFood().getId().equals(food.getId()) &&
                        ((item.getFoodVariant() == null && finalVariant == null) || 
                         (item.getFoodVariant() != null && finalVariant != null && item.getFoodVariant().getId().equals(finalVariant.getId()))) &&
                         matchAddons(item.getAddons(), addons) &&
                         matchInstructions(item.getSpecialInstructions(), sanitizedInstructions))
                .findFirst();

        int currentTotalQty = cart.getItems().stream().mapToInt(CartItem::getQuantity).sum();
        if (currentTotalQty + request.getQuantity() > MAX_TOTAL_CART_ITEMS) {
            throw new BadRequestException("Cart cannot exceed " + MAX_TOTAL_CART_ITEMS + " total items");
        }

        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            int newQty = existingItem.getQuantity() + request.getQuantity();
            if (newQty > MAX_ITEM_QUANTITY) {
                throw new BadRequestException("Maximum quantity per item is " + MAX_ITEM_QUANTITY);
            }
            existingItem.setQuantity(newQty);
        } else {
            if (request.getQuantity() > MAX_ITEM_QUANTITY) {
                throw new BadRequestException("Maximum quantity per item is " + MAX_ITEM_QUANTITY);
            }
            CartItem newItem = new CartItem();
            newItem.setCart(cart);
            newItem.setFood(food);
            newItem.setFoodVariant(variant);
            newItem.setQuantity(request.getQuantity());
            newItem.setSpecialInstructions(sanitizedInstructions);
            
            List<CartItemAddon> cartItemAddons = addons.stream().map(a -> {
                CartItemAddon cia = new CartItemAddon();
                cia.setCartItem(newItem);
                cia.setFoodAddon(a);
                return cia;
            }).collect(Collectors.toList());
            
            newItem.setAddons(cartItemAddons);
            cart.getItems().add(newItem);
            
            // Set restaurant if this is the first item
            if (cart.getRestaurant() == null) {
                cart.setRestaurant(food.getRestaurant());
            }
        }

        return mapToResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse updateItemQuantity(Long itemId, int quantity) {
        Cart cart = getOrCreateCart();
        
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
                
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new BadRequestException("Item does not belong to your cart");
        }

        if (quantity <= 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
            if (cart.getItems().isEmpty()) {
                cart.setRestaurant(null);
            }
        } else {
            if (quantity > MAX_ITEM_QUANTITY) {
                throw new BadRequestException("Maximum quantity per item is " + MAX_ITEM_QUANTITY);
            }
            int otherTotalQty = cart.getItems().stream()
                    .filter(i -> !i.getId().equals(itemId))
                    .mapToInt(CartItem::getQuantity)
                    .sum();
            if (otherTotalQty + quantity > MAX_TOTAL_CART_ITEMS) {
                throw new BadRequestException("Cart cannot exceed " + MAX_TOTAL_CART_ITEMS + " total items");
            }
            item.setQuantity(quantity);
        }

        return mapToResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long itemId) {
        return updateItemQuantity(itemId, 0);
    }

    @Override
    @Transactional
    public CartResponse clearCart() {
        Cart cart = getOrCreateCart();
        cart.getItems().clear();
        cart.setRestaurant(null);
        return mapToResponse(cartRepository.save(cart));
    }

    private Cart getOrCreateCart() {
        Long userId = getCurrentUserId();
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Cart newCart = new Cart();
            newCart.setUser(user);
            return cartRepository.save(newCart);
        });
    }

    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof SecurityUser) {
            return ((SecurityUser) principal).getId();
        }
        throw new IllegalStateException("User not authenticated");
    }

    private boolean matchAddons(List<CartItemAddon> cartAddons, List<FoodAddon> requestAddons) {
        if (cartAddons.size() != requestAddons.size()) return false;
        List<Long> cartAddonIds = cartAddons.stream().map(a -> a.getFoodAddon().getId()).sorted().collect(Collectors.toList());
        List<Long> requestAddonIds = requestAddons.stream().map(FoodAddon::getId).sorted().collect(Collectors.toList());
        return cartAddonIds.equals(requestAddonIds);
    }

    private boolean matchInstructions(String instr1, String instr2) {
        if (instr1 == null && instr2 == null) return true;
        if (instr1 == null || instr2 == null) return false;
        return instr1.equals(instr2);
    }

    private CartResponse mapToResponse(Cart cart) {
        CartResponse response = new CartResponse();
        response.setId(cart.getId());
        
        BigDecimal subtotal = BigDecimal.ZERO;
        
        for (CartItem item : cart.getItems()) {
            BigDecimal variantPrice = BigDecimal.ZERO;
            FoodVariantResponse variantResp = null;
            if (item.getFoodVariant() != null) {
                variantPrice = item.getFoodVariant().getPrice();
                variantResp = FoodVariantResponse.builder()
                        .id(item.getFoodVariant().getId())
                        .name(item.getFoodVariant().getName())
                        .priceDifference(variantPrice)
                        .isAvailable(item.getFoodVariant().isAvailable())
                        .build();
            }

            BigDecimal addonsTotal = BigDecimal.ZERO;
            List<FoodAddonResponse> addonsResp = new ArrayList<>();
            for (CartItemAddon addon : item.getAddons()) {
                addonsTotal = addonsTotal.add(addon.getFoodAddon().getPrice());
                addonsResp.add(FoodAddonResponse.builder()
                        .id(addon.getFoodAddon().getId())
                        .name(addon.getFoodAddon().getName())
                        .price(addon.getFoodAddon().getPrice())
                        .isAvailable(addon.getFoodAddon().isAvailable())
                        .build());
            }

            BigDecimal unitPrice = MoneyUtil.calculateItemUnitPrice(
                    item.getFood().getBasePrice(),
                    variantPrice,
                    addonsTotal,
                    item.getFood().getDiscountPercent()
            );
            
            BigDecimal itemTotal = unitPrice.multiply(new BigDecimal(item.getQuantity()));
            subtotal = subtotal.add(itemTotal);
            
            response.getItems().add(CartItemResponse.builder()
                    .id(item.getId())
                    .foodId(item.getFood().getId())
                    .foodName(item.getFood().getName())
                    .foodImage(item.getFood().getImagePublicId())
                    .isVegetarian(item.getFood().isVegetarian())
                    .variant(variantResp)
                    .addons(addonsResp)
                    .quantity(item.getQuantity())
                    .specialInstructions(item.getSpecialInstructions())
                    .unitPrice(unitPrice)
                    .totalPrice(itemTotal)
                    .build());
        }
        
        response.setSubtotal(subtotal);
        response.setDiscountAmount(BigDecimal.ZERO); // For coupons, will handle in checkout
        
        Restaurant restaurant = cart.getRestaurant();
        if (restaurant == null && !cart.getItems().isEmpty()) {
            restaurant = cart.getItems().get(0).getFood().getRestaurant();
        }
        
        if (restaurant != null) {
            response.setRestaurantId(restaurant.getId());
            response.setRestaurantName(restaurant.getName());
            response.setRestaurantOpen(restaurant.isOpen());
            response.setRestaurantAcceptingOrders(restaurant.isAcceptingOrders());
            response.setMinimumOrderAmount(restaurant.getMinOrderAmount());
            
            response.setDeliveryFee(restaurant.getDeliveryFee());
            response.setTaxAmount(MoneyUtil.calculateTaxComponent(subtotal, restaurant.getTaxRatePercent()));
        } else {
            response.setDeliveryFee(BigDecimal.ZERO);
            response.setTaxAmount(BigDecimal.ZERO);
        }
        
        // Since MRP includes tax, we don't add taxAmount to the total.
        response.setTotalAmount(subtotal.add(response.getDeliveryFee()).subtract(response.getDiscountAmount()));
        
        return response;
    }
}
