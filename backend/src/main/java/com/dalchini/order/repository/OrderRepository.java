package com.dalchini.order.repository;

import com.dalchini.order.entity.Order;
import com.dalchini.order.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<Order> findByRestaurantIdOrderByCreatedAtDesc(Long restaurantId, Pageable pageable);
    Page<Order> findByRestaurantIdAndStatusOrderByCreatedAtDesc(Long restaurantId, OrderStatus status, Pageable pageable);
    List<Order> findByStatusIn(List<OrderStatus> statuses);
    List<Order> findByRestaurantIdAndStatusInOrderByCreatedAtAsc(Long restaurantId, List<OrderStatus> statuses);
    long countByRestaurantIdAndStatus(Long restaurantId, OrderStatus status);
    long countByStatus(OrderStatus status);
    long countByRestaurantIdAndStatusAndDeliveredAtBetween(Long restaurantId, OrderStatus status, LocalDateTime start, LocalDateTime end);
    long countByRestaurantIdAndStatusAndCancelledAtBetween(Long restaurantId, OrderStatus status, LocalDateTime start, LocalDateTime end);

    List<Order> findByRestaurantIdAndDeliveredAtBetweenOrderByDeliveredAtDesc(Long restaurantId, LocalDateTime start, LocalDateTime end);

    @Query("SELECT o FROM Order o LEFT JOIN o.deliveryAssignment da " +
           "WHERE o.orderType = 'DELIVERY' AND o.status = 'READY_FOR_PICKUP' " +
           "AND (da IS NULL OR da.status = 'CANCELLED') " +
           "ORDER BY o.createdAt ASC")
    List<Order> findAvailableForDelivery();

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status = 'DELIVERED'")
    BigDecimal sumTotalPlatformRevenue();

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.restaurant.id = :restaurantId AND o.status = 'DELIVERED' AND o.deliveredAt BETWEEN :start AND :end")
    BigDecimal sumRevenueByRestaurantAndDateRange(@Param("restaurantId") Long restaurantId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
