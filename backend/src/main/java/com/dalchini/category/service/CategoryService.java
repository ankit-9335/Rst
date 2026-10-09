package com.dalchini.category.service;

import com.dalchini.category.dto.CategoryRequest;
import com.dalchini.category.dto.CategoryResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getAllCategories(boolean includeInactive);
    CategoryResponse getCategoryById(Long id);
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Long id, CategoryRequest request);
    CategoryResponse uploadImage(Long id, MultipartFile file);
    void deleteCategory(Long id);
}
