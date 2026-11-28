package com.shopsphere.order.repository;

import com.shopsphere.order.entity.OrderRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRequestRepository extends JpaRepository<OrderRequest, Long> {
    List<OrderRequest> findByOrderId(Long orderId);
    List<OrderRequest> findByStatusOrderByRequestedAtDesc(OrderRequest.RequestStatus status);
    Optional<OrderRequest> findByOrderIdAndRequestTypeAndStatus(Long orderId, OrderRequest.RequestType requestType, OrderRequest.RequestStatus status);
}
