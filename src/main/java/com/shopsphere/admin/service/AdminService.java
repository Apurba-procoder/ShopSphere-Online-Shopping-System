package com.shopsphere.admin.service;

import com.shopsphere.admin.entity.AuditEvent;
import com.shopsphere.admin.repository.AuditEventRepository;
import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderRequest;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.repository.OrderRequestRepository;
import com.shopsphere.payment.service.PaymentService;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderRequestRepository orderRequestRepository;
    private final PaymentService paymentService;
    private final AuditEventRepository auditEventRepository;

    public AdminService(UserRepository userRepository,
                        ProductRepository productRepository,
                        CategoryRepository categoryRepository,
                        OrderRepository orderRepository,
                        OrderRequestRepository orderRequestRepository,
                        PaymentService paymentService,
                        AuditEventRepository auditEventRepository) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.orderRequestRepository = orderRequestRepository;
        this.paymentService = paymentService;
        this.auditEventRepository = auditEventRepository;
    }

    // FR-ADM-14: Audit event recording
    public void recordAudit(String actor, String action, String targetEntity, String targetId, String details) {
        AuditEvent event = new AuditEvent(actor, action, targetEntity, targetId, details);
        auditEventRepository.save(event);
    }

    // FR-ADM-03: User management with self-disable prevention
    @Transactional
    public void toggleUserAccountStatus(Long targetUserId, User.AccountStatus newStatus, User currentAdmin) {
        if (targetUserId.equals(currentAdmin.getId())) {
            throw new IllegalArgumentException("Administrators cannot disable their own accounts");
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setAccountStatus(newStatus);
        userRepository.save(user);

        recordAudit(currentAdmin.getEmail(), "UPDATE_USER_STATUS", "User", targetUserId.toString(),
                "Set status to " + newStatus);
    }

    // FR-ADM-04: Seller approval or rejection
    @Transactional
    public void reviewSeller(Long sellerUserId, boolean approve, User currentAdmin) {
        User seller = userRepository.findById(sellerUserId)
                .orElseThrow(() -> new IllegalArgumentException("Seller account not found"));

        if (seller.getRole() != User.Role.ROLE_SELLER) {
            throw new IllegalArgumentException("User is not a seller");
        }

        if (approve) {
            seller.setAccountStatus(User.AccountStatus.ACTIVE);
            recordAudit(currentAdmin.getEmail(), "APPROVE_SELLER", "User", sellerUserId.toString(), "Approved seller onboarding");
        } else {
            seller.setAccountStatus(User.AccountStatus.DISABLED);
            recordAudit(currentAdmin.getEmail(), "REJECT_SELLER", "User", sellerUserId.toString(), "Rejected seller onboarding");
        }
        userRepository.save(seller);
    }

    // FR-ADM-05: Product approval or rejection with reason
    @Transactional
    public void reviewProductListing(Long productId, boolean approve, String rejectionReason, User currentAdmin) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (approve) {
            product.setStatus(Product.ProductStatus.ACTIVE);
            product.setRejectionReason(null);
            recordAudit(currentAdmin.getEmail(), "APPROVE_PRODUCT", "Product", productId.toString(), "Approved listing: " + product.getName());
        } else {
            product.setStatus(Product.ProductStatus.REJECTED);
            product.setRejectionReason(rejectionReason != null ? rejectionReason.trim() : "Rejected by platform admin");
            recordAudit(currentAdmin.getEmail(), "REJECT_PRODUCT", "Product", productId.toString(), "Reason: " + product.getRejectionReason());
        }
        productRepository.save(product);
    }

    // FR-ADM-07: Category management
    @Transactional
    public void createCategory(String name, String slug, User currentAdmin) {
        if (categoryRepository.existsByNameIgnoreCase(name.trim())) {
            throw new IllegalArgumentException("Category with this name already exists");
        }
        Category cat = new Category(name.trim(), slug.trim().toLowerCase());
        categoryRepository.save(cat);
        recordAudit(currentAdmin.getEmail(), "CREATE_CATEGORY", "Category", name, "Created category " + name);
    }

    // FR-ADM-09: Decide return requests & trigger refund
    @Transactional
    public void decideReturnRequest(Long requestId, boolean approve, String notes, User currentAdmin) {
        OrderRequest req = orderRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Return request not found"));

        if (req.getStatus() != OrderRequest.RequestStatus.PENDING) {
            throw new IllegalStateException("Request is already decided");
        }

        req.setAdminNotes(notes != null ? notes.trim() : null);
        req.setDecidedAt(LocalDateTime.now());

        if (approve) {
            req.setStatus(OrderRequest.RequestStatus.APPROVED);
            Order order = req.getOrder();
            order.setOrderStatus(Order.OrderStatus.RETURNED);
            orderRepository.save(order);

            // Trigger simulated refund (FR-PM-11)
            paymentService.executeRefund(order);
            recordAudit(currentAdmin.getEmail(), "APPROVE_RETURN", "OrderRequest", requestId.toString(), "Approved return & initiated refund for " + order.getOrderNo());
        } else {
            req.setStatus(OrderRequest.RequestStatus.REJECTED);
            recordAudit(currentAdmin.getEmail(), "REJECT_RETURN", "OrderRequest", requestId.toString(), "Rejected return: " + notes);
        }
        orderRequestRepository.save(req);
    }

    // FR-ADM-13: Sales and order report aggregates
    public Map<String, Object> generateSalesReport() {
        Map<String, Object> stats = new HashMap<>();

        List<Order> allOrders = orderRepository.findAll();
        long totalOrders = allOrders.size();
        long paidOrders = allOrders.stream().filter(o -> o.getPaymentStatus() == Order.PaymentStatus.PAID).count();
        long deliveredOrders = allOrders.stream().filter(o -> o.getOrderStatus() == Order.OrderStatus.DELIVERED).count();
        long cancelledOrders = allOrders.stream().filter(o -> o.getOrderStatus() == Order.OrderStatus.CANCELLED).count();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getPaymentStatus() == Order.PaymentStatus.PAID)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.put("totalOrders", totalOrders);
        stats.put("paidOrders", paidOrders);
        stats.put("deliveredOrders", deliveredOrders);
        stats.put("cancelledOrders", cancelledOrders);
        stats.put("totalRevenue", totalRevenue);

        return stats;
    }
}
