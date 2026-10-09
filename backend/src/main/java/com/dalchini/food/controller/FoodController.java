package com.dalchini.food.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.food.dto.*;
import com.dalchini.food.service.FoodService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
@RequiredArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @GetMapping
    public ApiResponse<List<FoodResponse>> getAllFoods(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "false") boolean includeInactive,
            org.springframework.security.core.Authentication authentication) {
            
        boolean canViewInactive = authentication != null && 
                authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER") || a.getAuthority().equals("ROLE_ADMIN"));
                
        boolean fetchInactive = includeInactive && canViewInactive;
            
        return ApiResponse.success(foodService.getAllFoods(categoryId, fetchInactive));
    }

    @GetMapping("/{id}")
    public ApiResponse<FoodResponse> getFood(@PathVariable Long id) {
        return ApiResponse.success(foodService.getFoodById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FoodResponse> createFood(@Valid @RequestBody FoodRequest request) {
        return ApiResponse.success(foodService.createFood(request), "Food created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<FoodResponse> updateFood(
            @PathVariable Long id, 
            @Valid @RequestBody FoodRequest request) {
        return ApiResponse.success(foodService.updateFood(id, request), "Food updated successfully");
    }

    @PostMapping("/{id}/image")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<FoodResponse> uploadImage(
            @PathVariable Long id, 
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(foodService.uploadFoodImage(id, file), "Image uploaded successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<Void> deleteFood(@PathVariable Long id) {
        foodService.deleteFood(id);
        return ApiResponse.success(null, "Food deleted successfully");
    }
    
    // --- Variants ---
    
    @PostMapping("/{id}/variants")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FoodVariantResponse> addVariant(
            @PathVariable Long id, 
            @Valid @RequestBody FoodVariantRequest request) {
        return ApiResponse.success(foodService.addVariant(id, request), "Variant added successfully");
    }
    
    @PutMapping("/{id}/variants/{variantId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<FoodVariantResponse> updateVariant(
            @PathVariable Long id, 
            @PathVariable Long variantId,
            @Valid @RequestBody FoodVariantRequest request) {
        return ApiResponse.success(foodService.updateVariant(id, variantId, request), "Variant updated successfully");
    }
    
    @DeleteMapping("/{id}/variants/{variantId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<Void> deleteVariant(
            @PathVariable Long id, 
            @PathVariable Long variantId) {
        foodService.deleteVariant(id, variantId);
        return ApiResponse.success(null, "Variant deleted successfully");
    }
    
    // --- Addons ---
    
    @PostMapping("/{id}/addons")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<FoodAddonResponse> addAddon(
            @PathVariable Long id, 
            @Valid @RequestBody FoodAddonRequest request) {
        return ApiResponse.success(foodService.addAddon(id, request), "Addon added successfully");
    }
    
    @PutMapping("/{id}/addons/{addonId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<FoodAddonResponse> updateAddon(
            @PathVariable Long id, 
            @PathVariable Long addonId,
            @Valid @RequestBody FoodAddonRequest request) {
        return ApiResponse.success(foodService.updateAddon(id, addonId, request), "Addon updated successfully");
    }
    
    @DeleteMapping("/{id}/addons/{addonId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<Void> deleteAddon(
            @PathVariable Long id, 
            @PathVariable Long addonId) {
        foodService.deleteAddon(id, addonId);
        return ApiResponse.success(null, "Addon deleted successfully");
    }
}
