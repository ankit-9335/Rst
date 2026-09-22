package com.dalchini.food.entity;

import com.dalchini.category.entity.Category;
import com.dalchini.common.entity.BaseEntity;
import com.dalchini.restaurant.entity.Restaurant;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "foods")
@SQLRestriction("deleted_at IS NULL")
@EqualsAndHashCode(callSuper = true)
public class Food extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Builder.Default
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    private String imagePublicId;

    @Builder.Default
    @Column(nullable = false)
    private boolean isVegetarian = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean isAvailable = true;

    @Builder.Default
    private Integer preparationTimeMinutes = 15;

    @Builder.Default
    @Column(nullable = false)
    private int sortOrder = 0;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;

    private LocalDateTime deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Restaurant restaurant;

    @OneToMany(mappedBy = "food")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<FoodVariant> variants = new ArrayList<>();

    @OneToMany(mappedBy = "food")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<FoodAddon> addons = new ArrayList<>();
}
