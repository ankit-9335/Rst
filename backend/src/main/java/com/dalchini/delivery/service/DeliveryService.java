package com.dalchini.delivery.service;

import com.dalchini.delivery.dto.DeliveryAssignmentResponse;
import com.dalchini.delivery.dto.DeliveryPartnerResponse;
import com.dalchini.delivery.dto.DeliveryPartnerUpdateRequest;
import com.dalchini.delivery.dto.DeliveryStatsResponse;

import java.util.List;

public interface DeliveryService {
    DeliveryPartnerResponse getMyProfile();
    DeliveryPartnerResponse updateProfile(DeliveryPartnerUpdateRequest request);
    DeliveryPartnerResponse toggleAvailability(boolean available);
    List<DeliveryAssignmentResponse> getAvailableOrders();
    DeliveryAssignmentResponse claimOrder(Long orderId);
    DeliveryAssignmentResponse markPickedUp(Long orderId);
    DeliveryAssignmentResponse markDelivered(Long orderId, String notes);
    DeliveryAssignmentResponse getActiveDelivery();
    List<DeliveryAssignmentResponse> getDeliveryHistory();
    DeliveryStatsResponse getDeliveryStats();
    DeliveryAssignmentResponse assignOrderToPartner(Long orderId, Long partnerId);
}
