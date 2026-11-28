package com.shopsphere.order.repository;

import com.shopsphere.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNo(String orderNo);
    Optional<Order> findByOrderNoAndCustomerId(String orderNo, Long customerId);
    List<Order> findByCustomerIdOrderByPlacedAtDesc(Long customerId);
    List<Order> findAllByOrderByPlacedAtDesc();
    List<Order> findByOrderStatusOrderByPlacedAtDesc(Order.OrderStatus orderStatus);

    @Query("SELECT o FROM Order o WHERE (:status IS NULL OR o.orderStatus = :status) " +
           "AND (:startDate IS NULL OR o.placedAt >= :startDate) " +
           "AND (:endDate IS NULL OR o.placedAt <= :endDate) ORDER BY o.placedAt DESC")
    List<Order> filterOrders(
            @Param("status") Order.OrderStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    long countByOrderStatus(Order.OrderStatus orderStatus);

    @Query("SELECT DISTINCT o FROM Order o JOIN o.items i WHERE i.seller.id = :sellerId ORDER BY o.placedAt DESC")
    List<Order> findOrdersBySellerId(@Param("sellerId") Long sellerId);
}
