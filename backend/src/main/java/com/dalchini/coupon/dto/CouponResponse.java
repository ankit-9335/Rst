package com.dalchini.coupon.dto;

import com.dalchini.coupon.entity.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponResponse {
    private Long id;
    private String code;
    private String description;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal minOrderAmount;
    private BigDecimal maxDiscountAmount;
    private Integer totalUsageLimit;
    private int perUserLimit;
    private int timesUsed;
    private boolean active;
    private LocalDateTime validFrom;
    private LocalDateTime validUntil;
    private Long restaurantId;
    private LocalDateTime createdAt;
}
