package com.dalchini.delivery.repository;

import com.dalchini.delivery.entity.DeliveryAssignment;
import com.dalchini.delivery.entity.DeliveryAssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {
    Optional<DeliveryAssignment> findByOrderId(Long orderId);
    List<DeliveryAssignment> findByDeliveryPartnerIdAndStatusIn(Long partnerId, List<DeliveryAssignmentStatus> statuses);
    List<DeliveryAssignment> findByDeliveryPartnerIdOrderByCreatedAtDesc(Long partnerId);
}
