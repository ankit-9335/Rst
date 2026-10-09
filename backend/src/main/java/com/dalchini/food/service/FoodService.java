package com.dalchini.food.service;

import com.dalchini.food.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FoodService {
    List<FoodResponse> getAllFoods(Long categoryId, boolean includeInactive);
    FoodResponse getFoodById(Long id);
    FoodResponse createFood(FoodRequest request);
    FoodResponse updateFood(Long id, FoodRequest request);
    FoodResponse uploadFoodImage(Long id, MultipartFile file);
    void deleteFood(Long id);
    
    // Variants
    FoodVariantResponse addVariant(Long foodId, FoodVariantRequest request);
    FoodVariantResponse updateVariant(Long foodId, Long variantId, FoodVariantRequest request);
    void deleteVariant(Long foodId, Long variantId);
    
    // Addons
    FoodAddonResponse addAddon(Long foodId, FoodAddonRequest request);
    FoodAddonResponse updateAddon(Long foodId, Long addonId, FoodAddonRequest request);
    void deleteAddon(Long foodId, Long addonId);
}
