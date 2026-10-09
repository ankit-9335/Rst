package com.dalchini.address.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressResponse {
    private Long id;
    private String label;
    private String recipientName;
    private String phone;
    private String addressLine1;
    private String addressLine2;
    private String area;
    private String city;
    private String state;
    private String postalCode;
    private String landmark;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private boolean isDefault;
}
