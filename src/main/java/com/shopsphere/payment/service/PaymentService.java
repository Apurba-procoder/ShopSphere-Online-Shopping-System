package com.shopsphere.payment.service;

import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.delivery.service.DeliveryService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.payment.adapter.MockPaymentGateway;
import com.shopsphere.payment.entity.PaymentTransaction;
import com.shopsphere.payment.repository.PaymentTransactionRepository;
import com.shopsphere.user.entity.User;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentTransactionRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final DeliveryService deliveryService;

    public PaymentService(PaymentTransactionRepository paymentRepository,
                          OrderRepository orderRepository,
                          InventoryRepository inventoryRepository,
                          @Lazy DeliveryService deliveryService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.deliveryService = deliveryService;
    }

    public List<PaymentTransaction> getOrderPaymentHistory(Long orderId) {
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
    }

    public Optional<PaymentTransaction> getTransactionByRef(String txnRef) {
        return paymentRepository.findByTransactionRef(txnRef);
    }

    // FR-PM-02 & FR-PM-03: Validate order for payment
    public Order validateOrderForPayment(String orderNo, User customer) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderNo));

        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new SecurityException("Unauthorized access to order payment");
        }

        if (order.getOrderStatus() != Order.OrderStatus.PAYMENT_PENDING && order.getOrderStatus() != Order.OrderStatus.PAYMENT_FAILED) {
            throw new IllegalStateException("Order is not in a payable state");
        }

        return order;
    }

    // FR-PM-05 to FR-PM-10: Process Payment with Idempotency & Stock State Transition
    @Transactional
    public PaymentTransaction executePayment(String orderNo,
                                            User customer,
                                            PaymentTransaction.MockPaymentMethod method,
                                            String idempotencyKey,
                                            boolean simulateSuccess) {
        Order order = validateOrderForPayment(orderNo, customer);

        // FR-PM-09: Idempotency guarantee (return existing transaction if key reused)
        Optional<PaymentTransaction> existingTxn = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingTxn.isPresent()) {
            return existingTxn.get();
        }

        // Call deterministic mock gateway
        MockPaymentGateway.AuthorizationResponse response = MockPaymentGateway.processAuthorization(
                idempotencyKey, order.getTotalAmount(), method, simulateSuccess
        );

        PaymentTransaction txn = new PaymentTransaction();
        txn.setOrder(order);
        txn.setAmount(order.getTotalAmount());
        txn.setPaymentMethod(method);
        txn.setIdempotencyKey(idempotencyKey);
        txn.setOperationType(PaymentTransaction.OperationType.PAYMENT);

        if (response.successful()) {
            // FR-OM-10: Payment Success -> CONFIRMED, PAID, commit stock, create shipment
            txn.setStatus(PaymentTransaction.TransactionStatus.SUCCESS);
            txn.setTransactionRef(response.authorizationReference());

            order.setOrderStatus(Order.OrderStatus.CONFIRMED);
            order.setPaymentStatus(Order.PaymentStatus.PAID);

            // Convert reserved stock to permanently deducted
            for (OrderItem item : order.getItems()) {
                Inventory inv = item.getProduct().getInventory();
                inv.setReservedQty(Math.max(0, inv.getReservedQty() - item.getQuantity()));
                inv.setUpdatedAt(LocalDateTime.now());
                inventoryRepository.save(inv);
            }

            orderRepository.save(order);
            paymentRepository.save(txn);

            // FR-DT-01: Automatically create shipment for confirmed and paid order
            deliveryService.createShipmentForOrder(order);
        } else {
            // FR-OM-11: Payment Failed -> PAYMENT_FAILED, unlock reserved stock
            txn.setStatus(PaymentTransaction.TransactionStatus.FAILED);
            txn.setTransactionRef("FAIL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            txn.setFailureReason(response.failureReason());

            order.setOrderStatus(Order.OrderStatus.PAYMENT_FAILED);
            order.setPaymentStatus(Order.PaymentStatus.FAILED);

            // Release reserved stock back to available
            for (OrderItem item : order.getItems()) {
                Inventory inv = item.getProduct().getInventory();
                inv.setReservedQty(Math.max(0, inv.getReservedQty() - item.getQuantity()));
                inv.setAvailableQty(inv.getAvailableQty() + item.getQuantity());
                inv.setUpdatedAt(LocalDateTime.now());
                inventoryRepository.save(inv);
            }

            orderRepository.save(order);
            paymentRepository.save(txn);
        }

        return txn;
    }

    // FR-PM-11 & FR-PM-12: Trigger simulated refund
    @Transactional
    public PaymentTransaction executeRefund(Order order) {
        if (order.getPaymentStatus() != Order.PaymentStatus.PAID) {
            throw new IllegalStateException("Only paid orders can be refunded");
        }

        // FR-PM-12: Prevent duplicate refunds
        if (paymentRepository.existsByOrderIdAndOperationTypeAndStatus(order.getId(), PaymentTransaction.OperationType.REFUND, PaymentTransaction.TransactionStatus.SUCCESS)) {
            throw new IllegalStateException("Order has already been refunded");
        }

        MockPaymentGateway.AuthorizationResponse response = MockPaymentGateway.processRefund(
                order.getOrderNo(), order.getTotalAmount()
        );

        PaymentTransaction refundTxn = new PaymentTransaction();
        refundTxn.setOrder(order);
        refundTxn.setAmount(order.getTotalAmount());
        refundTxn.setPaymentMethod(PaymentTransaction.MockPaymentMethod.UPI_MOCK);
        refundTxn.setIdempotencyKey(UUID.randomUUID().toString());
        refundTxn.setOperationType(PaymentTransaction.OperationType.REFUND);
        refundTxn.setStatus(PaymentTransaction.TransactionStatus.SUCCESS);
        refundTxn.setTransactionRef(response.authorizationReference());

        order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
        orderRepository.save(order);

        return paymentRepository.save(refundTxn);
    }
}
