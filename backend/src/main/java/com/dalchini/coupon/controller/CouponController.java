package com.dalchini.coupon.controller;

import com.dalchini.common.dto.ApiResponse;
import com.dalchini.coupon.dto.CouponRequest;
import com.dalchini.coupon.dto.CouponResponse;
import com.dalchini.coupon.dto.CouponValidationResponse;
import com.dalchini.coupon.service.CouponService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @GetMapping
    public ApiResponse<List<CouponResponse>> getActiveCoupons() {
        return ApiResponse.success(couponService.getCoupons(false));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<List<CouponResponse>> getAllCoupons() {
        return ApiResponse.success(couponService.getCoupons(true));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<CouponResponse> getCouponById(@PathVariable Long id) {
        return ApiResponse.success(couponService.getCouponById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponResponse> createCoupon(@Valid @RequestBody CouponRequest request) {
        return ApiResponse.success(couponService.createCoupon(request), "Coupon created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<CouponResponse> updateCoupon(
            @PathVariable Long id,
            @Valid @RequestBody CouponRequest request) {
        return ApiResponse.success(couponService.updateCoupon(id, request), "Coupon updated successfully");
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<CouponResponse> toggleActive(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ApiResponse.success(couponService.toggleCouponActive(id, active), "Coupon status updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ApiResponse<Void> deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return ApiResponse.success(null, "Coupon deleted successfully");
    }

    @PostMapping("/validate")
    public ApiResponse<CouponValidationResponse> validateCoupon(
            @RequestParam String code,
            @RequestParam(required = false) BigDecimal subtotal) {
        return ApiResponse.success(couponService.validateCoupon(code, subtotal));
    }
}
