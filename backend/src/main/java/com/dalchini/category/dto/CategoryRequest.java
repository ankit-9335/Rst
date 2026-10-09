package com.dalchini.category.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryRequest {
    @NotBlank(message = "Name is required")
    private String name;
    
    private String description;
    
    private String imageUrl; // If updating image directly without file upload
    
    private boolean active = true;
    
    private Integer sortOrder = 0;
}
