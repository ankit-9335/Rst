package com.dalchini.review.repository;

import com.dalchini.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByFoodIdAndIsVisibleTrueAndDeletedAtIsNullOrderByCreatedAtDesc(Long foodId);
    Optional<Review> findByUserIdAndOrderIdAndFoodId(Long userId, Long orderId, Long foodId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.food.id = :foodId AND r.isVisible = true AND r.deletedAt IS NULL")
    Double findAverageRatingByFoodId(@Param("foodId") Long foodId);
}
