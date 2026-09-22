package com.dalchini.delivery.entity;

import com.dalchini.common.entity.BaseEntity;
import com.dalchini.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "delivery_partners")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryPartner extends BaseEntity {

    @Column
    private String vehicleType;

    @Column
    private String vehicleNumber;

    @Builder.Default
    @Column(nullable = false)
    private boolean isAvailable = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean isActive = true;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    @ToString.Exclude
    private User user;

    @Builder.Default
    @OneToMany(mappedBy = "deliveryPartner")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<DeliveryAssignment> assignments = new ArrayList<>();
}
