package com.dalchini.coupon.repository;

import com.dalchini.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCodeAndDeletedAtIsNull(String code);
    List<Coupon> findByRestaurantIdAndIsActiveTrueAndDeletedAtIsNull(Long restaurantId);
    List<Coupon> findByRestaurantIdAndDeletedAtIsNull(Long restaurantId);
}
