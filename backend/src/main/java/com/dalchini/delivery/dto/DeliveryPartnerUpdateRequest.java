package com.dalchini.delivery.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPartnerUpdateRequest {
    @NotBlank(message = "Vehicle type is required (e.g. Bike, Scooter, Car)")
    private String vehicleType;

    @NotBlank(message = "Vehicle registration number is required")
    private String vehicleNumber;
}
