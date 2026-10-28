package com.dalchini.dashboard.admin.dto;

import com.dalchini.user.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Role role;
    private boolean active;
    private boolean emailVerified;
    private LocalDateTime createdAt;
    private Long deliveryPartnerId;
    private String vehicleType;
    private String vehicleNumber;
    private Boolean partnerAvailable;
}
