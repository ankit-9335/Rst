package com.dalchini.coupon.service;

import com.dalchini.coupon.dto.CouponValidationResponse;
import com.dalchini.coupon.entity.Coupon;
import com.dalchini.coupon.entity.DiscountType;
import com.dalchini.coupon.repository.CouponRepository;
import com.dalchini.coupon.repository.CouponUsageRepository;
import com.dalchini.restaurant.repository.RestaurantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CouponUsageRepository couponUsageRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @InjectMocks
    private CouponServiceImpl couponService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("validateCoupon applies percentage discount with max cap")
    void testValidatePercentageCouponWithCap() {
        Coupon coupon = Coupon.builder()
                .code("SAVE20")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .minOrderAmount(new BigDecimal("200"))
                .maxDiscountAmount(new BigDecimal("100"))
                .isActive(true)
                .validFrom(LocalDateTime.now().minusDays(1))
                .validUntil(LocalDateTime.now().plusDays(5))
                .timesUsed(0)
                .perUserLimit(1)
                .build();
        coupon.setId(1L);

        when(couponRepository.findByCodeAndDeletedAtIsNull("SAVE20")).thenReturn(Optional.of(coupon));

        // Subtotal 1000 -> 20% = 200, capped at 100
        CouponValidationResponse response = couponService.validateCoupon("save20", new BigDecimal("1000"));

        assertThat(response.isValid()).isTrue();
        assertThat(response.getCode()).isEqualTo("SAVE20");
        assertThat(response.getDiscountAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("validateCoupon applies flat discount capped at subtotal")
    void testValidateFlatCoupon() {
        Coupon coupon = Coupon.builder()
                .code("FLAT150")
                .discountType(DiscountType.FLAT)
                .discountValue(new BigDecimal("150"))
                .minOrderAmount(new BigDecimal("100"))
                .isActive(true)
                .validFrom(LocalDateTime.now().minusDays(1))
                .validUntil(LocalDateTime.now().plusDays(5))
                .timesUsed(0)
                .perUserLimit(2)
                .build();
        coupon.setId(2L);

        when(couponRepository.findByCodeAndDeletedAtIsNull("FLAT150")).thenReturn(Optional.of(coupon));

        CouponValidationResponse response = couponService.validateCoupon("FLAT150", new BigDecimal("120"));

        assertThat(response.isValid()).isTrue();
        assertThat(response.getDiscountAmount()).isEqualByComparingTo("120.00");
    }

    @Test
    @DisplayName("validateCoupon rejects when subtotal is below minOrderAmount")
    void testValidateCouponBelowMinAmount() {
        Coupon coupon = Coupon.builder()
                .code("BIGORDER")
                .discountType(DiscountType.FLAT)
                .discountValue(new BigDecimal("100"))
                .minOrderAmount(new BigDecimal("500"))
                .isActive(true)
                .validFrom(LocalDateTime.now().minusDays(1))
                .validUntil(LocalDateTime.now().plusDays(5))
                .build();
        coupon.setId(3L);

        when(couponRepository.findByCodeAndDeletedAtIsNull("BIGORDER")).thenReturn(Optional.of(coupon));

        CouponValidationResponse response = couponService.validateCoupon("BIGORDER", new BigDecimal("350"));

        assertThat(response.isValid()).isFalse();
        assertThat(response.getMessage()).contains("Minimum order amount");
    }

    @Test
    @DisplayName("validateCoupon rejects expired or inactive coupon")
    void testValidateCouponExpiredOrInactive() {
        Coupon expired = Coupon.builder()
                .code("OLD")
                .isActive(true)
                .validFrom(LocalDateTime.now().minusDays(10))
                .validUntil(LocalDateTime.now().minusDays(1))
                .build();
        expired.setId(4L);

        when(couponRepository.findByCodeAndDeletedAtIsNull("OLD")).thenReturn(Optional.of(expired));

        CouponValidationResponse expiredRes = couponService.validateCoupon("OLD", new BigDecimal("500"));
        assertThat(expiredRes.isValid()).isFalse();
        assertThat(expiredRes.getMessage()).contains("expired");

        Coupon inactive = Coupon.builder().code("OFF").isActive(false).build();
        inactive.setId(5L);
        when(couponRepository.findByCodeAndDeletedAtIsNull("OFF")).thenReturn(Optional.of(inactive));

        CouponValidationResponse inactiveRes = couponService.validateCoupon("OFF", new BigDecimal("500"));
        assertThat(inactiveRes.isValid()).isFalse();
        assertThat(inactiveRes.getMessage()).contains("inactive");
    }
}
