package com.dalchini.coupon.service;

import com.dalchini.coupon.dto.CouponRequest;
import com.dalchini.coupon.dto.CouponResponse;
import com.dalchini.coupon.dto.CouponValidationResponse;

import java.math.BigDecimal;
import java.util.List;

public interface CouponService {
    CouponResponse createCoupon(CouponRequest request);
    CouponResponse updateCoupon(Long id, CouponRequest request);
    CouponResponse toggleCouponActive(Long id, boolean active);
    void deleteCoupon(Long id);
    List<CouponResponse> getCoupons(boolean includeInactive);
    CouponResponse getCouponById(Long id);
    CouponValidationResponse validateCoupon(String code, BigDecimal subtotal);
}
