package com.shopsphere.payment.repository;

import com.shopsphere.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByIdempotencyKey(String idempotencyKey);
    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);
    List<PaymentTransaction> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    List<PaymentTransaction> findAllByOrderByCreatedAtDesc();
    boolean existsByOrderIdAndOperationTypeAndStatus(Long orderId, PaymentTransaction.OperationType operationType, PaymentTransaction.TransactionStatus status);
}
