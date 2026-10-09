package com.dalchini.category.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.category.dto.CategoryRequest;
import com.dalchini.category.dto.CategoryResponse;
import com.dalchini.category.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> getAllCategories(
            @RequestParam(required = false, defaultValue = "false") boolean includeInactive,
            org.springframework.security.core.Authentication authentication) {
            
        boolean canViewInactive = authentication != null && 
                authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER") || a.getAuthority().equals("ROLE_ADMIN"));
                
        boolean fetchInactive = includeInactive && canViewInactive;
        
        return ApiResponse.success(categoryService.getAllCategories(fetchInactive));
    }

    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> getCategory(@PathVariable Long id) {
        return ApiResponse.success(categoryService.getCategoryById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success(categoryService.createCategory(request), "Category created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<CategoryResponse> updateCategory(
            @PathVariable Long id, 
            @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success(categoryService.updateCategory(id, request), "Category updated successfully");
    }

    @PostMapping("/{id}/image")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<CategoryResponse> uploadImage(
            @PathVariable Long id, 
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(categoryService.uploadImage(id, file), "Image uploaded successfully");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
        return ApiResponse.success(null, "Category deleted successfully");
    }
}
