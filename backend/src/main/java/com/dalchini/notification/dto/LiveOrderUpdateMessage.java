package com.dalchini.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveOrderUpdateMessage {
    private Long orderId;
    private String orderNumber;
    private String status;
    private String message;
    private LocalDateTime timestamp;
}
