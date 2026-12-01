package com.dalchini.category.service;

import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.category.dto.CategoryRequest;
import com.dalchini.category.dto.CategoryResponse;
import com.dalchini.category.entity.Category;
import com.dalchini.category.repository.CategoryRepository;
import com.dalchini.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final com.dalchini.restaurant.repository.RestaurantRepository restaurantRepository;
    private final StorageService storageService;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories(boolean includeInactive) {
        List<Category> categories = includeInactive ? 
                categoryRepository.findAll() : 
                categoryRepository.findAll().stream().filter(Category::isActive).collect(Collectors.toList());
                
        return categories.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        return mapToResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        com.dalchini.restaurant.entity.Restaurant restaurant = restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
                
        Category category = new Category();
        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setImagePublicId(request.getImageUrl());
        category.setRestaurant(restaurant);
        category.setActive(request.isActive());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        
        return mapToResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
                
        category.setName(request.getName());
        category.setDescription(request.getDescription());
        
        if (request.getImageUrl() != null) {
            category.setImagePublicId(request.getImageUrl());
        }
        
        category.setActive(request.isActive());
        
        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }
        
        return mapToResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse uploadImage(Long id, MultipartFile file) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
                
        String newImageUrl = storageService.uploadImage(file, "categories");
        category.setImagePublicId(newImageUrl);
        
        return mapToResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        category.setActive(false);
        category.setDeletedAt(java.time.LocalDateTime.now());
        categoryRepository.save(category);
    }

    private CategoryResponse mapToResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .imageUrl(category.getImagePublicId())
                .active(category.isActive())
                .sortOrder(category.getSortOrder())
                .build();
    }
}
