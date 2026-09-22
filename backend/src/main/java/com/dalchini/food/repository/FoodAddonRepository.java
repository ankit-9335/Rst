package com.dalchini.food.repository;

import com.dalchini.food.entity.FoodAddon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodAddonRepository extends JpaRepository<FoodAddon, Long> {
    List<FoodAddon> findByFoodIdAndIsActiveTrueOrderBySortOrderAsc(Long foodId);
}
