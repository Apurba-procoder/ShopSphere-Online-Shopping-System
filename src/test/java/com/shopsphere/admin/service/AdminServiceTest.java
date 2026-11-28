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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderRequestRepository requestRepository;
    @Mock
    private PaymentService paymentService;
    @Mock
    private AuditEventRepository auditEventRepository;

    @InjectMocks
    private AdminService adminService;

    private User admin;
    private User customer;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@shopsphere.test");
        admin.setRole(User.Role.ROLE_ADMIN);
        admin.setAccountStatus(User.AccountStatus.ACTIVE);

        customer = new User();
        customer.setId(2L);
        customer.setEmail("customer@shopsphere.test");
        customer.setRole(User.Role.ROLE_CUSTOMER);
        customer.setAccountStatus(User.AccountStatus.ACTIVE);
    }

    @Test
    void toggleUserAccountStatus_SelfDisablePrevention() {
        // Admin disabling self must fail
        assertThatThrownBy(() -> adminService.toggleUserAccountStatus(1L, User.AccountStatus.DISABLED, admin))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Administrators cannot disable their own accounts");
    }

    @Test
    void toggleUserAccountStatus_Success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(customer));
        when(userRepository.save(any(User.class))).thenReturn(customer);

        adminService.toggleUserAccountStatus(2L, User.AccountStatus.LOCKED, admin);

        assertThat(customer.getAccountStatus()).isEqualTo(User.AccountStatus.LOCKED);
        verify(auditEventRepository).save(any(AuditEvent.class));
    }

    @Test
    void reviewProductListing_Approve() {
        Product product = new Product();
        product.setId(10L);
        product.setStatus(Product.ProductStatus.PENDING_APPROVAL);

        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        adminService.reviewProductListing(10L, true, null, admin);

        assertThat(product.getStatus()).isEqualTo(Product.ProductStatus.ACTIVE);
        verify(productRepository).save(product);
        verify(auditEventRepository).save(any(AuditEvent.class));
    }

    @Test
    void reviewProductListing_RejectSetsReason() {
        Product product = new Product();
        product.setId(10L);
        product.setStatus(Product.ProductStatus.PENDING_APPROVAL);

        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        adminService.reviewProductListing(10L, false, "Inadequate product details", admin);

        assertThat(product.getStatus()).isEqualTo(Product.ProductStatus.REJECTED);
        assertThat(product.getRejectionReason()).isEqualTo("Inadequate product details");
        verify(productRepository).save(product);
        verify(auditEventRepository).save(any(AuditEvent.class));
    }

    @Test
    void generateSalesReport_CalculatesCorrectAggregates() {
        Order o1 = new Order();
        o1.setPaymentStatus(Order.PaymentStatus.PAID);
        o1.setOrderStatus(Order.OrderStatus.CONFIRMED);
        o1.setTotalAmount(new BigDecimal("1500.00"));

        Order o2 = new Order();
        o2.setPaymentStatus(Order.PaymentStatus.PAID);
        o2.setOrderStatus(Order.OrderStatus.DELIVERED);
        o2.setTotalAmount(new BigDecimal("500.00"));

        when(orderRepository.findAll()).thenReturn(List.of(o1, o2));

        java.util.Map<String, Object> report = adminService.generateSalesReport();

        assertThat(report.get("totalOrders")).isEqualTo(2L);
        assertThat(report.get("paidOrders")).isEqualTo(2L);
        assertThat((BigDecimal) report.get("totalRevenue")).isEqualByComparingTo(new BigDecimal("2000.00"));
        assertThat(report.get("deliveredOrders")).isEqualTo(1L);
    }
}
