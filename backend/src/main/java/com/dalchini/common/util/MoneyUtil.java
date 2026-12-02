package com.dalchini.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MoneyUtil {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    private MoneyUtil() {}

    public static BigDecimal calculateDiscount(BigDecimal price, BigDecimal discountPercent) {
        if (price == null || discountPercent == null) {
            return BigDecimal.ZERO;
        }
        return price.multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), SCALE, ROUNDING);
    }

    public static BigDecimal applyDiscount(BigDecimal price, BigDecimal discountPercent) {
        if (price == null) return BigDecimal.ZERO;
        if (discountPercent == null) return price.setScale(SCALE, ROUNDING);
        
        BigDecimal discount = calculateDiscount(price, discountPercent);
        return price.subtract(discount).setScale(SCALE, ROUNDING);
    }

    /**
     * Canonical item unit-price calculation shared by Cart, Order, and Quote logic.
     * Rule: (basePrice + variantPrice + addonsTotal) with food discountPercent applied.
     */
    public static BigDecimal calculateItemUnitPrice(
            BigDecimal basePrice,
            BigDecimal variantPrice,
            BigDecimal addonsTotal,
            BigDecimal discountPercent) {
        BigDecimal combined = (basePrice != null ? basePrice : BigDecimal.ZERO)
                .add(variantPrice != null ? variantPrice : BigDecimal.ZERO)
                .add(addonsTotal != null ? addonsTotal : BigDecimal.ZERO);
        return applyDiscount(combined, discountPercent);
    }

    public static BigDecimal calculateTaxComponent(BigDecimal mrpPrice, BigDecimal taxRatePercent) {
        if (mrpPrice == null || taxRatePercent == null) {
            return BigDecimal.ZERO;
        }
        // Tax Component = MRP - (MRP / (1 + TaxRate / 100))
        BigDecimal onePlusTax = BigDecimal.ONE.add(taxRatePercent.divide(BigDecimal.valueOf(100), SCALE + 2, ROUNDING));
        BigDecimal basePrice = mrpPrice.divide(onePlusTax, SCALE, ROUNDING);
        return mrpPrice.subtract(basePrice).setScale(SCALE, ROUNDING);
    }

    public static long toPaise(BigDecimal amount) {
        if (amount == null) return 0L;
        return amount.multiply(BigDecimal.valueOf(100)).longValue();
    }

    public static BigDecimal fromPaise(long paise) {
        return BigDecimal.valueOf(paise).divide(BigDecimal.valueOf(100), SCALE, ROUNDING);
    }

    public static boolean isPositive(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public static BigDecimal sum(BigDecimal... amounts) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal amount : amounts) {
            if (amount != null) {
                total = total.add(amount);
            }
        }
        return total.setScale(SCALE, ROUNDING);
    }
}
