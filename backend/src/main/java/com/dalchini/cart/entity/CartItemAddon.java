package com.dalchini.cart.entity;

import com.dalchini.food.entity.FoodAddon;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "cart_item_addons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItemAddon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_item_id", nullable = false)
    @ToString.Exclude
    private CartItem cartItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_addon_id", nullable = false)
    @ToString.Exclude
    private FoodAddon foodAddon;
}
