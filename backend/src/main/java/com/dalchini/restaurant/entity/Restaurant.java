package com.dalchini.restaurant.entity;

import com.dalchini.category.entity.Category;
import com.dalchini.common.entity.BaseEntity;
import com.dalchini.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "restaurants")
@EqualsAndHashCode(callSuper = true)
public class Restaurant extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String description;

    private String phone;

    private String email;

    private String addressLine;

    private String city;

    private String state;

    private String postalCode;

    @Column(precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(precision = 11, scale = 8)
    private BigDecimal longitude;

    private String logoPublicId;

    private String bannerPublicId;

    @Column(columnDefinition = "JSON")
    private String openingHours;

    @Builder.Default
    @Column(nullable = false)
    private boolean isOpen = true;

    @Builder.Default
    @Column(nullable = false)
    private boolean manualClosed = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean isAcceptingOrders = true;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minOrderAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal taxRatePercent;

    @Column(precision = 10, scale = 2)
    private BigDecimal deliveryRadiusKm;

    private Integer averagePreparationTimeMinutes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User owner;

    @OneToMany(mappedBy = "restaurant")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Category> categories = new ArrayList<>();
}
