package com.donxfood.api.repository;

import com.donxfood.api.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    @Query("SELECT oi.product.name, SUM(oi.quantity) as totalQty FROM OrderItem oi " +
           "WHERE oi.order.restaurant.id = :restaurantId " +
           "AND oi.order.createdAt BETWEEN :start AND :end " +
           "GROUP BY oi.product.name ORDER BY totalQty DESC")
    List<Object[]> findTopSellingProducts(@Param("restaurantId") Long restaurantId,
                                          @Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);
}
