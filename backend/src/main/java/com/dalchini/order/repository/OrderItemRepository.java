package com.dalchini.order.repository;

import com.dalchini.order.entity.OrderItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("SELECT i.foodNameSnapshot as foodName, SUM(i.quantity) as totalQuantity, SUM(i.itemTotal) as totalRevenue " +
           "FROM OrderItem i WHERE i.order.restaurant.id = :restaurantId " +
           "AND i.order.status = 'DELIVERED' " +
           "AND i.order.deliveredAt BETWEEN :start AND :end " +
           "GROUP BY i.foodNameSnapshot ORDER BY SUM(i.quantity) DESC")
    List<Object[]> findTopSellingItems(@Param("restaurantId") Long restaurantId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end,
                                       Pageable pageable);
}
