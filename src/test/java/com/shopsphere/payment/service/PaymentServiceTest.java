package com.shopsphere.payment.service;

import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.delivery.service.DeliveryService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.payment.entity.PaymentTransaction;
import com.shopsphere.payment.repository.PaymentTransactionRepository;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentTransactionRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private DeliveryService deliveryService;

    @InjectMocks
    private PaymentService paymentService;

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
        inventory.setAvailableQty(8);
        inventory.setReservedQty(2);
        product.setInventory(inventory);

        order = new Order();
        order.setId(100L);
        order.setOrderNo("ORD-TEST-001");
        order.setCustomer(customer);
        order.setTotalAmount(new BigDecimal("1999.00"));
        order.setOrderStatus(Order.OrderStatus.PAYMENT_PENDING);
        order.setPaymentStatus(Order.PaymentStatus.PENDING);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(2);
        order.getItems().add(item);
    }

    @Test
    @DisplayName("Successful mock payment commits reserved inventory and confirms order")
    void testExecutePaymentSuccess() {
        when(orderRepository.findByOrderNo("ORD-TEST-001")).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("KEY-123")).thenReturn(Optional.empty());

        PaymentTransaction txn = paymentService.executePayment(
                "ORD-TEST-001", customer, PaymentTransaction.MockPaymentMethod.UPI_MOCK, "KEY-123", true
        );

        assertNotNull(txn);
        assertEquals(PaymentTransaction.TransactionStatus.SUCCESS, txn.getStatus());
        assertTrue(txn.getTransactionRef().startsWith("TXN-OK-"));
        assertEquals(Order.OrderStatus.CONFIRMED, order.getOrderStatus());
        assertEquals(Order.PaymentStatus.PAID, order.getPaymentStatus());

        // Verify reserved stock is committed (deducted from reservedQty)
        assertEquals(0, inventory.getReservedQty());
        assertEquals(8, inventory.getAvailableQty());
        verify(inventoryRepository).save(inventory);
        verify(orderRepository).save(order);
        verify(paymentRepository).save(txn);
        verify(deliveryService).createShipmentForOrder(order);
    }

    @Test
    @DisplayName("Failed mock payment releases reserved stock back to available stock")
    void testExecutePaymentFailure() {
        when(orderRepository.findByOrderNo("ORD-TEST-001")).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("KEY-456")).thenReturn(Optional.empty());

        PaymentTransaction txn = paymentService.executePayment(
                "ORD-TEST-001", customer, PaymentTransaction.MockPaymentMethod.CARD_MOCK, "KEY-456", false
        );

        assertNotNull(txn);
        assertEquals(PaymentTransaction.TransactionStatus.FAILED, txn.getStatus());
        assertTrue(txn.getTransactionRef().startsWith("FAIL-"));
        assertEquals(Order.OrderStatus.PAYMENT_FAILED, order.getOrderStatus());
        assertEquals(Order.PaymentStatus.FAILED, order.getPaymentStatus());

        // Verify reserved stock is restored back to available
        assertEquals(0, inventory.getReservedQty());
        assertEquals(10, inventory.getAvailableQty()); // 8 + 2
        verify(inventoryRepository).save(inventory);
        verify(orderRepository).save(order);
        verify(paymentRepository).save(txn);
        verify(deliveryService, never()).createShipmentForOrder(any());
    }

    @Test
    @DisplayName("Idempotency guarantee returns existing transaction without re-processing")
    void testIdempotentPaymentRequest() {
        PaymentTransaction existing = new PaymentTransaction();
        existing.setIdempotencyKey("KEY-REUSED");
        existing.setStatus(PaymentTransaction.TransactionStatus.SUCCESS);

        when(orderRepository.findByOrderNo("ORD-TEST-001")).thenReturn(Optional.of(order));
        when(paymentRepository.findByIdempotencyKey("KEY-REUSED")).thenReturn(Optional.of(existing));

        PaymentTransaction txn = paymentService.executePayment(
                "ORD-TEST-001", customer, PaymentTransaction.MockPaymentMethod.NETBANKING_MOCK, "KEY-REUSED", true
        );

        assertSame(existing, txn);
        verify(orderRepository, never()).save(order);
    }

    @Test
    @DisplayName("Execute refund sets status to REFUNDED and creates refund transaction")
    void testExecuteRefundSuccess() {
        order.setPaymentStatus(Order.PaymentStatus.PAID);
        when(paymentRepository.existsByOrderIdAndOperationTypeAndStatus(100L, PaymentTransaction.OperationType.REFUND, PaymentTransaction.TransactionStatus.SUCCESS))
                .thenReturn(false);
        when(paymentRepository.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentTransaction refund = paymentService.executeRefund(order);

        assertNotNull(refund);
        assertEquals(PaymentTransaction.OperationType.REFUND, refund.getOperationType());
        assertEquals(PaymentTransaction.TransactionStatus.SUCCESS, refund.getStatus());
        assertEquals(Order.PaymentStatus.REFUNDED, order.getPaymentStatus());
        verify(orderRepository).save(order);
    }
}
