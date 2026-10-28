package com.dalchini.coupon.service;

import com.dalchini.common.exception.BadRequestException;
import com.dalchini.common.exception.ResourceNotFoundException;
import com.dalchini.common.util.MoneyUtil;
import com.dalchini.coupon.dto.CouponRequest;
import com.dalchini.coupon.dto.CouponResponse;
import com.dalchini.coupon.dto.CouponValidationResponse;
import com.dalchini.coupon.entity.Coupon;
import com.dalchini.coupon.entity.DiscountType;
import com.dalchini.coupon.repository.CouponRepository;
import com.dalchini.coupon.repository.CouponUsageRepository;
import com.dalchini.restaurant.entity.Restaurant;
import com.dalchini.restaurant.repository.RestaurantRepository;
import com.dalchini.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final CouponUsageRepository couponUsageRepository;
    private final RestaurantRepository restaurantRepository;

    @Override
    @Transactional
    public CouponResponse createCoupon(CouponRequest request) {
        String cleanCode = request.getCode().trim().toUpperCase();
        if (couponRepository.findByCodeAndDeletedAtIsNull(cleanCode).isPresent()) {
            throw new BadRequestException("Coupon with code '" + cleanCode + "' already exists");
        }

        Restaurant restaurant = getRestaurant();

        Coupon coupon = Coupon.builder()
                .code(cleanCode)
                .description(request.getDescription())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : BigDecimal.ZERO)
                .maxDiscountAmount(request.getMaxDiscountAmount())
                .totalUsageLimit(request.getTotalUsageLimit())
                .perUserLimit(request.getPerUserLimit())
                .isActive(request.isActive())
                .validFrom(request.getValidFrom())
                .validUntil(request.getValidUntil())
                .restaurant(restaurant)
                .build();

        Coupon saved = couponRepository.save(coupon);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CouponResponse updateCoupon(Long id, CouponRequest request) {
        Coupon coupon = getCouponEntity(id);

        String cleanCode = request.getCode().trim().toUpperCase();
        if (!coupon.getCode().equalsIgnoreCase(cleanCode)) {
            Optional<Coupon> existing = couponRepository.findByCodeAndDeletedAtIsNull(cleanCode);
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                throw new BadRequestException("Coupon with code '" + cleanCode + "' already exists");
            }
        }

        coupon.setCode(cleanCode);
        coupon.setDescription(request.getDescription());
        coupon.setDiscountType(request.getDiscountType());
        coupon.setDiscountValue(request.getDiscountValue());
        coupon.setMinOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : BigDecimal.ZERO);
        coupon.setMaxDiscountAmount(request.getMaxDiscountAmount());
        coupon.setTotalUsageLimit(request.getTotalUsageLimit());
        coupon.setPerUserLimit(request.getPerUserLimit());
        coupon.setActive(request.isActive());
        coupon.setValidFrom(request.getValidFrom());
        coupon.setValidUntil(request.getValidUntil());

        Coupon saved = couponRepository.save(coupon);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public CouponResponse toggleCouponActive(Long id, boolean active) {
        Coupon coupon = getCouponEntity(id);
        coupon.setActive(active);
        Coupon saved = couponRepository.save(coupon);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void deleteCoupon(Long id) {
        Coupon coupon = getCouponEntity(id);
        coupon.setDeletedAt(LocalDateTime.now());
        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CouponResponse> getCoupons(boolean includeInactive) {
        Restaurant restaurant = getRestaurant();
        List<Coupon> coupons;
        if (includeInactive) {
            coupons = couponRepository.findByRestaurantIdAndDeletedAtIsNull(restaurant.getId());
        } else {
            coupons = couponRepository.findByRestaurantIdAndIsActiveTrueAndDeletedAtIsNull(restaurant.getId());
        }

        return coupons.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CouponResponse getCouponById(Long id) {
        return mapToResponse(getCouponEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CouponValidationResponse validateCoupon(String code, BigDecimal subtotal) {
        if (code == null || code.trim().isEmpty()) {
            return CouponValidationResponse.builder().valid(false).message("Coupon code cannot be empty").build();
        }

        String cleanCode = code.trim().toUpperCase();
        Optional<Coupon> couponOpt = couponRepository.findByCodeAndDeletedAtIsNull(cleanCode);
        if (couponOpt.isEmpty()) {
            return CouponValidationResponse.builder().valid(false).code(cleanCode).message("Coupon not found").build();
        }

        Coupon coupon = couponOpt.get();
        if (!coupon.isActive()) {
            return CouponValidationResponse.builder().valid(false).code(cleanCode).message("Coupon is inactive").build();
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getValidFrom())) {
            return CouponValidationResponse.builder().valid(false).code(cleanCode).message("Coupon is not yet active").build();
        }
        if (now.isAfter(coupon.getValidUntil())) {
            return CouponValidationResponse.builder().valid(false).code(cleanCode).message("Coupon has expired").build();
        }

        if (coupon.getTotalUsageLimit() != null && coupon.getTimesUsed() >= coupon.getTotalUsageLimit()) {
            return CouponValidationResponse.builder().valid(false).code(cleanCode).message("Coupon usage limit has been reached").build();
        }

        if (subtotal != null && coupon.getMinOrderAmount() != null && subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            return CouponValidationResponse.builder()
                    .valid(false)
                    .code(cleanCode)
                    .message("Minimum order amount of ₹" + coupon.getMinOrderAmount().toPlainString() + " required to use this coupon")
                    .build();
        }

        Long currentUserId = getCurrentUserIdSafe();
        if (currentUserId != null) {
            long userUsage = couponUsageRepository.countByCouponIdAndUserId(coupon.getId(), currentUserId);
            if (userUsage >= coupon.getPerUserLimit()) {
                return CouponValidationResponse.builder()
                        .valid(false)
                        .code(cleanCode)
                        .message("You have already used this coupon the maximum allowed times (" + coupon.getPerUserLimit() + ")")
                        .build();
            }
        }

        BigDecimal discountAmount;
        if (subtotal == null) {
            subtotal = BigDecimal.ZERO;
        }

        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discountAmount = MoneyUtil.calculateDiscount(subtotal, coupon.getDiscountValue());
            if (coupon.getMaxDiscountAmount() != null && discountAmount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discountAmount = coupon.getMaxDiscountAmount();
            }
        } else {
            discountAmount = coupon.getDiscountValue().min(subtotal);
        }

        return CouponValidationResponse.builder()
                .valid(true)
                .code(cleanCode)
                .discountAmount(discountAmount)
                .message("Coupon applied successfully")
                .build();
    }

    private Coupon getCouponEntity(Long id) {
        return couponRepository.findById(id)
                .filter(c -> c.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found with id: " + id));
    }

    private Restaurant getRestaurant() {
        return restaurantRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant configuration not found"));
    }

    private Long getCurrentUserIdSafe() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof SecurityUser) {
                return ((SecurityUser) principal).getId();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private CouponResponse mapToResponse(Coupon coupon) {
        return CouponResponse.builder()
                .id(coupon.getId())
                .code(coupon.getCode())
                .description(coupon.getDescription())
                .discountType(coupon.getDiscountType())
                .discountValue(coupon.getDiscountValue())
                .minOrderAmount(coupon.getMinOrderAmount())
                .maxDiscountAmount(coupon.getMaxDiscountAmount())
                .totalUsageLimit(coupon.getTotalUsageLimit())
                .perUserLimit(coupon.getPerUserLimit())
                .timesUsed(coupon.getTimesUsed())
                .active(coupon.isActive())
                .validFrom(coupon.getValidFrom())
                .validUntil(coupon.getValidUntil())
                .restaurantId(coupon.getRestaurant().getId())
                .createdAt(coupon.getCreatedAt())
                .build();
    }
}
