package com.shopsphere.order.service;

import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.entity.OrderRequest;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.repository.OrderRequestRepository;
import com.shopsphere.payment.service.PaymentService;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderRequestRepository requestRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private OrderService orderService;

    private User customer;
    private Order order;
    private Product product;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);

        product = new Product();
        product.setId(10L);

        inventory = new Inventory();
        inventory.setAvailableQty(5);
        product.setInventory(inventory);

        order = new Order();
        order.setId(100L);
        order.setOrderNo("ORD-TEST-999");
        order.setCustomer(customer);
        order.setOrderStatus(Order.OrderStatus.CONFIRMED);
        order.setPaymentStatus(Order.PaymentStatus.PAID);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(2);
        order.getItems().add(item);
    }

    @Test
    @DisplayName("Cancel order restores stock, triggers refund if paid, and sets CANCELLED status")
    void testCancelOrderSuccess() {
        when(orderRepository.findByOrderNoAndCustomerId("ORD-TEST-999", 1L)).thenReturn(Optional.of(order));

        orderService.cancelOrder("ORD-TEST-999", customer, "Found better alternative");

        assertEquals(Order.OrderStatus.CANCELLED, order.getOrderStatus());
        assertEquals(7, inventory.getAvailableQty()); // 5 + 2 restored
        verify(inventoryRepository).save(inventory);
        verify(paymentService).executeRefund(order);
        verify(requestRepository).save(any(OrderRequest.class));
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Cancel order fails if order has already reached SHIPPED or DELIVERED status")
    void testCancelDisallowedStatusFails() {
        order.setOrderStatus(Order.OrderStatus.SHIPPED);
        when(orderRepository.findByOrderNoAndCustomerId("ORD-TEST-999", 1L)).thenReturn(Optional.of(order));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                orderService.cancelOrder("ORD-TEST-999", customer, "Change of mind"));

        assertTrue(ex.getMessage().contains("Order cannot be cancelled in status"));
        verify(paymentService, never()).executeRefund(any());
    }

    @Test
    @DisplayName("Accessing order detail belonging to another customer throws SecurityException")
    void testOrderDetailAccessControl() {
        when(orderRepository.findByOrderNoAndCustomerId("ORD-TEST-999", 999L)).thenReturn(Optional.empty());

        SecurityException ex = assertThrows(SecurityException.class, () ->
                orderService.getCustomerOrderDetail("ORD-TEST-999", 999L));

        assertTrue(ex.getMessage().contains("Unauthorized access"));
    }
}
