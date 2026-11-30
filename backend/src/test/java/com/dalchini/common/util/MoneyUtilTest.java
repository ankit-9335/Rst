package com.dalchini.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyUtilTest {

    @Test
    @DisplayName("calculateDiscount correctly computes percentage discount")
    void testCalculateDiscount() {
        BigDecimal price = new BigDecimal("500.00");
        BigDecimal discountPercent = new BigDecimal("20");

        BigDecimal discount = MoneyUtil.calculateDiscount(price, discountPercent);
        assertThat(discount).isEqualByComparingTo("100.00");

        // Null checks
        assertThat(MoneyUtil.calculateDiscount(null, discountPercent)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(MoneyUtil.calculateDiscount(price, null)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("applyDiscount subtracts discount from price")
    void testApplyDiscount() {
        BigDecimal price = new BigDecimal("250.00");
        BigDecimal discountPercent = new BigDecimal("10");

        BigDecimal discounted = MoneyUtil.applyDiscount(price, discountPercent);
        assertThat(discounted).isEqualByComparingTo("225.00");

        // Null checks
        assertThat(MoneyUtil.applyDiscount(null, discountPercent)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(MoneyUtil.applyDiscount(price, null)).isEqualByComparingTo(price);
    }

    @Test
    @DisplayName("calculateTaxComponent computes included tax from MRP")
    void testCalculateTaxComponent() {
        BigDecimal mrp = new BigDecimal("105.00");
        BigDecimal taxRate = new BigDecimal("5.00");

        BigDecimal tax = MoneyUtil.calculateTaxComponent(mrp, taxRate);
        assertThat(tax).isEqualByComparingTo("5.00");

        assertThat(MoneyUtil.calculateTaxComponent(null, taxRate)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(MoneyUtil.calculateTaxComponent(mrp, null)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("toPaise and fromPaise handle currency conversion")
    void testPaiseConversion() {
        BigDecimal rupees = new BigDecimal("149.50");
        long paise = MoneyUtil.toPaise(rupees);
        assertThat(paise).isEqualTo(14950L);

        BigDecimal convertedBack = MoneyUtil.fromPaise(paise);
        assertThat(convertedBack).isEqualByComparingTo("149.50");

        assertThat(MoneyUtil.toPaise(null)).isEqualTo(0L);
    }

    @Test
    @DisplayName("isPositive verifies strictly positive values")
    void testIsPositive() {
        assertThat(MoneyUtil.isPositive(new BigDecimal("0.01"))).isTrue();
        assertThat(MoneyUtil.isPositive(BigDecimal.ZERO)).isFalse();
        assertThat(MoneyUtil.isPositive(new BigDecimal("-5.00"))).isFalse();
        assertThat(MoneyUtil.isPositive(null)).isFalse();
    }

    @Test
    @DisplayName("sum accumulates variable number of amounts safely")
    void testSum() {
        BigDecimal total = MoneyUtil.sum(
                new BigDecimal("10.50"),
                null,
                new BigDecimal("20.25"),
                new BigDecimal("0.25")
        );
        assertThat(total).isEqualByComparingTo("31.00");
    }
}
