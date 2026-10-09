package com.dalchini.food.service;

import com.dalchini.category.entity.Category;
import com.dalchini.category.repository.CategoryRepository;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.food.dto.*;
import com.dalchini.food.entity.Food;
import com.dalchini.food.entity.FoodAddon;
import com.dalchini.food.entity.FoodVariant;
import com.dalchini.food.repository.FoodAddonRepository;
import com.dalchini.food.repository.FoodRepository;
import com.dalchini.food.repository.FoodVariantRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FoodServiceImpl implements FoodService {

    private final FoodRepository foodRepository;
    private final FoodVariantRepository variantRepository;
    private final FoodAddonRepository addonRepository;
    private final CategoryRepository categoryRepository;
    private final RestaurantRepository restaurantRepository;
    private final StorageService storageService;

    @Override
    @Transactional(readOnly = true)
    public List<FoodResponse> getAllFoods(Long categoryId, boolean includeInactive) {
        List<Food> foods;
        if (categoryId != null) {
            foods = includeInactive ? 
                    foodRepository.findAll().stream().filter(f -> f.getCategory().getId().equals(categoryId)).collect(Collectors.toList()) : 
                    foodRepository.findByCategoryIdAndIsActiveTrueAndIsAvailableTrueOrderBySortOrderAsc(categoryId);
        } else {
            foods = includeInactive ? 
                    foodRepository.findAll() : 
                    foodRepository.findAll().stream().filter(f -> f.isActive() && f.isAvailable()).collect(Collectors.toList());
        }
        return foods.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public FoodResponse getFoodById(Long id) {
        Food food = foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
        return mapToResponse(food);
    }

    @Override
    @Transactional
    public FoodResponse createFood(FoodRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
                
        Restaurant restaurant = restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
                
        Food food = new Food();
        food.setName(request.getName());
        food.setDescription(request.getDescription());
        food.setBasePrice(request.getBasePrice());
        food.setDiscountPercent(request.getDiscountPercent());
        food.setCategory(category);
        food.setRestaurant(restaurant);
        food.setVegetarian(request.isVegetarian());
        food.setAvailable(request.isAvailable());
        food.setPreparationTimeMinutes(request.getPreparationTimeMinutes());
        food.setSortOrder(request.getSortOrder());
        food.setActive(request.isActive());
        
        return mapToResponse(foodRepository.save(food));
    }

    @Override
    @Transactional
    public FoodResponse updateFood(Long id, FoodRequest request) {
        Food food = foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        if (!food.getCategory().getId().equals(request.getCategoryId())) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            food.setCategory(category);
        }
                
        food.setName(request.getName());
        food.setDescription(request.getDescription());
        food.setBasePrice(request.getBasePrice());
        food.setDiscountPercent(request.getDiscountPercent());
        food.setVegetarian(request.isVegetarian());
        food.setAvailable(request.isAvailable());
        food.setPreparationTimeMinutes(request.getPreparationTimeMinutes());
        food.setSortOrder(request.getSortOrder());
        food.setActive(request.isActive());
        
        return mapToResponse(foodRepository.save(food));
    }

    @Override
    @Transactional
    public FoodResponse uploadFoodImage(Long id, MultipartFile file) {
        Food food = foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        String imageUrl = storageService.uploadImage(file, "foods");
        food.setImagePublicId(imageUrl);
        
        return mapToResponse(foodRepository.save(food));
    }

    @Override
    @Transactional
    public void deleteFood(Long id) {
        Food food = foodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        // Soft delete
        food.setActive(false);
        food.setAvailable(false);
        food.setDeletedAt(LocalDateTime.now());
        foodRepository.save(food);
    }

    @Override
    @Transactional
    public FoodVariantResponse addVariant(Long foodId, FoodVariantRequest request) {
        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        FoodVariant variant = new FoodVariant();
        variant.setFood(food);
        variant.setName(request.getName());
        variant.setPrice(request.getPriceDifference());
        variant.setAvailable(request.isAvailable());
        
        return mapToVariantResponse(variantRepository.save(variant));
    }

    @Override
    @Transactional
    public FoodVariantResponse updateVariant(Long foodId, Long variantId, FoodVariantRequest request) {
        FoodVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
                
        if (!variant.getFood().getId().equals(foodId)) {
            throw new ResourceNotFoundException("Variant does not belong to this food");
        }
        
        variant.setName(request.getName());
        variant.setPrice(request.getPriceDifference());
        variant.setAvailable(request.isAvailable());
        
        return mapToVariantResponse(variantRepository.save(variant));
    }

    @Override
    @Transactional
    public void deleteVariant(Long foodId, Long variantId) {
        FoodVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
                
        if (!variant.getFood().getId().equals(foodId)) {
            throw new ResourceNotFoundException("Variant does not belong to this food");
        }
        
        variantRepository.delete(variant);
    }

    @Override
    @Transactional
    public FoodAddonResponse addAddon(Long foodId, FoodAddonRequest request) {
        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
                
        FoodAddon addon = new FoodAddon();
        addon.setFood(food);
        addon.setName(request.getName());
        addon.setPrice(request.getPrice());
        addon.setAvailable(request.isAvailable());
        
        return mapToAddonResponse(addonRepository.save(addon));
    }

    @Override
    @Transactional
    public FoodAddonResponse updateAddon(Long foodId, Long addonId, FoodAddonRequest request) {
        FoodAddon addon = addonRepository.findById(addonId)
                .orElseThrow(() -> new ResourceNotFoundException("Addon not found"));
                
        if (!addon.getFood().getId().equals(foodId)) {
            throw new ResourceNotFoundException("Addon does not belong to this food");
        }
        
        addon.setName(request.getName());
        addon.setPrice(request.getPrice());
        addon.setAvailable(request.isAvailable());
        
        return mapToAddonResponse(addonRepository.save(addon));
    }

    @Override
    @Transactional
    public void deleteAddon(Long foodId, Long addonId) {
        FoodAddon addon = addonRepository.findById(addonId)
                .orElseThrow(() -> new ResourceNotFoundException("Addon not found"));
                
        if (!addon.getFood().getId().equals(foodId)) {
            throw new ResourceNotFoundException("Addon does not belong to this food");
        }
        
        addonRepository.delete(addon);
    }

    private FoodResponse mapToResponse(Food food) {
        return FoodResponse.builder()
                .id(food.getId())
                .name(food.getName())
                .description(food.getDescription())
                .basePrice(food.getBasePrice())
                .discountPercent(food.getDiscountPercent())
                .imagePublicId(food.getImagePublicId())
                .isVegetarian(food.isVegetarian())
                .isAvailable(food.isAvailable())
                .preparationTimeMinutes(food.getPreparationTimeMinutes())
                .sortOrder(food.getSortOrder())
                .isActive(food.isActive())
                .categoryId(food.getCategory().getId())
                .categoryName(food.getCategory().getName())
                .variants(food.getVariants().stream().map(this::mapToVariantResponse).collect(Collectors.toList()))
                .addons(food.getAddons().stream().map(this::mapToAddonResponse).collect(Collectors.toList()))
                .build();
    }
    
    private FoodVariantResponse mapToVariantResponse(FoodVariant variant) {
        return FoodVariantResponse.builder()
                .id(variant.getId())
                .name(variant.getName())
                .priceDifference(variant.getPrice())
                .isAvailable(variant.isAvailable())
                .build();
    }
    
    private FoodAddonResponse mapToAddonResponse(FoodAddon addon) {
        return FoodAddonResponse.builder()
                .id(addon.getId())
                .name(addon.getName())
                .price(addon.getPrice())
                .isAvailable(addon.isAvailable())
                .build();
    }
}
