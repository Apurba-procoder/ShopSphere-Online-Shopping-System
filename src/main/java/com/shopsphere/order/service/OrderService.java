package com.shopsphere.order.service;

import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.entity.OrderRequest;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.repository.OrderRequestRepository;
import com.shopsphere.payment.service.PaymentService;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderRequestRepository requestRepository;
    private final InventoryRepository inventoryRepository;
    private final PaymentService paymentService;

    public OrderService(OrderRepository orderRepository,
                        OrderRequestRepository requestRepository,
                        InventoryRepository inventoryRepository,
                        PaymentService paymentService) {
        this.orderRepository = orderRepository;
        this.requestRepository = requestRepository;
        this.inventoryRepository = inventoryRepository;
        this.paymentService = paymentService;
    }

    // FR-OM-13: Customer order history list (newest first)
    public List<Order> getCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByPlacedAtDesc(customerId);
    }

    // FR-SELL-03: View orders containing the seller's items
    public List<Order> getOrdersForSeller(Long sellerId) {
        return orderRepository.findOrdersBySellerId(sellerId);
    }

    // FR-OM-14 & FR-OM-15: Customer order detail with ownership protection
    public Order getCustomerOrderDetail(String orderNo, Long customerId) {
        return orderRepository.findByOrderNoAndCustomerId(orderNo, customerId)
                .orElseThrow(() -> new SecurityException("Unauthorized access or order not found"));
    }

    // FR-OM-19 & FR-OM-20: Order cancellation handling
    @Transactional
    public void cancelOrder(String orderNo, User customer, String reason) {
        Order order = getCustomerOrderDetail(orderNo, customer.getId());

        // Eligibility check (only while PAYMENT_PENDING, CONFIRMED or PACKED) (FR-OM-19)
        if (order.getOrderStatus() != Order.OrderStatus.PAYMENT_PENDING &&
            order.getOrderStatus() != Order.OrderStatus.CONFIRMED &&
            order.getOrderStatus() != Order.OrderStatus.PACKED) {
            throw new IllegalStateException("Order cannot be cancelled in status: " + order.getOrderStatus());
        }

        order.setOrderStatus(Order.OrderStatus.CANCELLED);

        // Record cancellation request row
        OrderRequest request = new OrderRequest();
        request.setOrder(order);
        request.setRequestType(OrderRequest.RequestType.CANCELLATION);
        request.setStatus(OrderRequest.RequestStatus.APPROVED);
        request.setReason(reason != null ? reason.trim() : "Cancelled by customer");
        request.setDecidedAt(LocalDateTime.now());
        requestRepository.save(request);

        // FR-OM-20: Restore stock
        for (OrderItem item : order.getItems()) {
            Inventory inv = item.getProduct().getInventory();
            inv.setAvailableQty(inv.getAvailableQty() + item.getQuantity());
            inv.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inv);
        }

        // FR-OM-20 & FR-PM-11: Trigger simulated refund if order was paid
        if (order.getPaymentStatus() == Order.PaymentStatus.PAID) {
            paymentService.executeRefund(order);
        }

        orderRepository.save(order);
    }

    // FR-OM-21: Return request within 7 days of delivery
    @Transactional
    public void requestReturn(String orderNo, User customer, String reason) {
        Order order = getCustomerOrderDetail(orderNo, customer.getId());

        if (order.getOrderStatus() != Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Returns are only allowed for DELIVERED orders");
        }

        if (order.getDeliveredAt() != null && LocalDateTime.now().isAfter(order.getDeliveredAt().plusDays(7))) {
            throw new IllegalStateException("Return window has expired (7 days policy)");
        }

        OrderRequest request = new OrderRequest();
        request.setOrder(order);
        request.setRequestType(OrderRequest.RequestType.RETURN);
        request.setStatus(OrderRequest.RequestStatus.PENDING);
        request.setReason(reason.trim());
        requestRepository.save(request);
    }
}
