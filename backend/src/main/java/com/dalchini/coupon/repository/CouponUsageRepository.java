package com.dalchini.coupon.repository;

import com.dalchini.coupon.entity.CouponUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CouponUsageRepository extends JpaRepository<CouponUsage, Long> {
    long countByCouponIdAndUserId(Long couponId, Long userId);
    boolean existsByCouponIdAndOrderId(Long couponId, Long orderId);
}
