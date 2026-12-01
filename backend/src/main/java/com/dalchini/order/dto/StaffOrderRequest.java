package com.dalchini.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StaffOrderRequest {

    @NotBlank(message = "Table number or counter label is required")
    private String tableNumber;

    private String customerName;
    private String customerPhone;
    private String specialInstructions;

    @NotEmpty(message = "At least one menu item is required")
    @Valid
    private List<StaffOrderItemRequest> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StaffOrderItemRequest {
        @NotNull(message = "Food ID is required")
        private Long foodId;

        @Min(value = 1, message = "Quantity must be at least 1")
        private int quantity = 1;
    }
}
