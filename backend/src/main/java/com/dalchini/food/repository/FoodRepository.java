package com.dalchini.food.repository;

import com.dalchini.food.entity.Food;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodRepository extends JpaRepository<Food, Long> {
    List<Food> findByCategoryIdAndIsActiveTrueAndIsAvailableTrueOrderBySortOrderAsc(Long categoryId);
    List<Food> findByRestaurantIdAndIsActiveTrueOrderBySortOrderAsc(Long restaurantId);
    List<Food> findByRestaurantIdAndIsActiveTrueAndNameContainingIgnoreCase(Long restaurantId, String name);
}
