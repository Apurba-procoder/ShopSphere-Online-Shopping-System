package com.shopsphere.admin.controller;

import com.shopsphere.admin.repository.AuditEventRepository;
import com.shopsphere.admin.service.AdminService;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.delivery.entity.Shipment;
import com.shopsphere.delivery.repository.ShipmentRepository;
import com.shopsphere.delivery.service.DeliveryService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderRequest;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.repository.OrderRequestRepository;
import com.shopsphere.payment.repository.PaymentTransactionRepository;
import com.shopsphere.review.entity.Review;
import com.shopsphere.review.service.ReviewService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderRequestRepository requestRepository;
    private final PaymentTransactionRepository paymentRepository;
    private final ShipmentRepository shipmentRepository;
    private final DeliveryService deliveryService;
    private final ReviewService reviewService;
    private final AuditEventRepository auditEventRepository;
    private final SecurityUtils securityUtils;

    public AdminController(AdminService adminService,
                           UserRepository userRepository,
                           ProductRepository productRepository,
                           CategoryRepository categoryRepository,
                           OrderRepository orderRepository,
                           OrderRequestRepository requestRepository,
                           PaymentTransactionRepository paymentRepository,
                           ShipmentRepository shipmentRepository,
                           DeliveryService deliveryService,
                           ReviewService reviewService,
                           AuditEventRepository auditEventRepository,
                           SecurityUtils securityUtils) {
        this.adminService = adminService;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.requestRepository = requestRepository;
        this.paymentRepository = paymentRepository;
        this.shipmentRepository = shipmentRepository;
        this.deliveryService = deliveryService;
        this.reviewService = reviewService;
        this.auditEventRepository = auditEventRepository;
        this.securityUtils = securityUtils;
    }

    // Dashboard Overview
    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        model.addAttribute("stats", adminService.generateSalesReport());
        model.addAttribute("recentAuditEvents", auditEventRepository.findAllByOrderByTimestampDesc());
        return "admin/dashboard";
    }

    // FR-ADM-03: Manage Users & Self-Disable Prevention
    @GetMapping("/users")
    public String manageUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("currentAdmin", securityUtils.getRequiredCurrentUser());
        return "admin/user-management";
    }

    @PostMapping("/users/{id}/status")
    public String changeUserStatus(@PathVariable("id") Long userId,
                                   @RequestParam("status") User.AccountStatus status,
                                   RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            adminService.toggleUserAccountStatus(userId, status, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Account status updated.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    // FR-ADM-04: Seller Approvals
    @GetMapping("/sellers/approvals")
    public String sellerApprovals(Model model) {
        List<User> pendingSellers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.ROLE_SELLER && u.getAccountStatus() == User.AccountStatus.PENDING_APPROVAL)
                .toList();
        model.addAttribute("pendingSellers", pendingSellers);
        return "admin/seller-approvals";
    }

    @PostMapping("/sellers/{id}/review")
    public String reviewSeller(@PathVariable("id") Long sellerId,
                               @RequestParam("approve") boolean approve,
                               RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            adminService.reviewSeller(sellerId, approve, admin);
            redirectAttributes.addFlashAttribute("successMessage", approve ? "Seller approved." : "Seller rejected.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/sellers/approvals";
    }

    // Product Approvals & Inventory Overview
    @GetMapping("/products/approvals")
    public String productApprovals(Model model) {
        List<Product> pendingProducts = productRepository.findByStatus(Product.ProductStatus.PENDING_APPROVAL);
        model.addAttribute("pendingProducts", pendingProducts);
        return "admin/product-approvals";
    }

    // Overall product inventory & listings overview for Admin
    @GetMapping("/products/inventory")
    public String viewProductInventory(Model model) {
        List<Product> allProducts = productRepository.findAll();
        model.addAttribute("products", allProducts);
        return "admin/product-inventory";
    }

    @PostMapping("/products/{id}/status")
    public String updateProductStatusByAdmin(@PathVariable("id") Long productId,
                                            @RequestParam("status") Product.ProductStatus status,
                                            RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));
            product.setStatus(status);
            productRepository.save(product);
            adminService.recordAudit(admin.getEmail(), "UPDATE_PRODUCT_STATUS", "Product", productId.toString(),
                    "Updated status to " + status);
            redirectAttributes.addFlashAttribute("successMessage", "Product status updated to " + status);
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/products/inventory";
    }

    @PostMapping("/products/{id}/review")
    public String reviewProduct(@PathVariable("id") Long productId,
                                @RequestParam("approve") boolean approve,
                                @RequestParam(value = "rejectionReason", required = false) String rejectionReason,
                                RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            adminService.reviewProductListing(productId, approve, rejectionReason, admin);
            redirectAttributes.addFlashAttribute("successMessage", approve ? "Product listing approved." : "Product rejected with reason.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/products/approvals";
    }

    // FR-ADM-07: Category Management
    @GetMapping("/categories")
    public String manageCategories(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/category-management";
    }

    @PostMapping("/categories/create")
    public String createCategory(@RequestParam("name") String name,
                                 @RequestParam("slug") String slug,
                                 RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            adminService.createCategory(name, slug, admin);
            redirectAttributes.addFlashAttribute("successMessage", "Category created successfully.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    // FR-ADM-08: Order Oversight
    @GetMapping("/orders")
    public String manageOrders(Model model) {
        model.addAttribute("orders", orderRepository.findAllByOrderByPlacedAtDesc());
        return "admin/order-monitoring";
    }

    // FR-ADM-09: Return Decisions
    @GetMapping("/returns")
    public String viewReturns(Model model) {
        model.addAttribute("pendingReturns", requestRepository.findByStatusOrderByRequestedAtDesc(OrderRequest.RequestStatus.PENDING));
        return "admin/return-requests";
    }

    @PostMapping("/returns/{id}/decide")
    public String decideReturn(@PathVariable("id") Long requestId,
                               @RequestParam("approve") boolean approve,
                               @RequestParam(value = "notes", required = false) String notes,
                               RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        try {
            adminService.decideReturnRequest(requestId, approve, notes, admin);
            redirectAttributes.addFlashAttribute("successMessage", approve ? "Return approved and refund issued." : "Return rejected.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/returns";
    }

    // FR-ADM-12: Read-Only Payment Ledger
    @GetMapping("/payments")
    public String viewPayments(Model model) {
        model.addAttribute("transactions", paymentRepository.findAllByOrderByCreatedAtDesc());
        return "admin/payment-audit";
    }

    // FR-DT-04: Shipment Simulator Advance Control
    @GetMapping("/shipments/simulator")
    public String shipmentSimulator(Model model) {
        model.addAttribute("shipments", shipmentRepository.findAllByOrderByCreatedAtDesc());
        return "admin/shipment-controller";
    }

    @PostMapping("/shipments/{id}/advance")
    public String advanceShipment(@PathVariable("id") Long shipmentId, RedirectAttributes redirectAttributes) {
        try {
            Shipment shipment = deliveryService.advanceShipmentStatus(shipmentId);
            redirectAttributes.addFlashAttribute("successMessage", 
                    "Shipment " + shipment.getTrackingNo() + " advanced to: " + shipment.getStatus().name());
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/shipments/simulator";
    }

    // FR-RF-08: Moderate Reviews (Hide / Restore)
    @GetMapping("/reviews")
    public String manageReviews(Model model) {
        model.addAttribute("reviews", reviewService.getAllReviews());
        return "admin/review-moderation";
    }

    @PostMapping("/reviews/{id}/status")
    public String toggleReviewStatus(@PathVariable("id") Long reviewId,
                                     @RequestParam("status") Review.ReviewStatus status,
                                     RedirectAttributes redirectAttributes) {
        User admin = securityUtils.getRequiredCurrentUser();
        reviewService.setReviewStatus(reviewId, status);
        adminService.recordAudit(admin.getEmail(), "MODERATE_REVIEW", "Review", reviewId.toString(), "Set status to " + status);
        redirectAttributes.addFlashAttribute("successMessage", "Review status updated to " + status);
        return "redirect:/admin/reviews";
    }

    // FR-ADM-13: Sales Report
    @GetMapping("/reports/sales")
    public String viewSalesReport(Model model) {
        model.addAttribute("stats", adminService.generateSalesReport());
        model.addAttribute("orders", orderRepository.findAllByOrderByPlacedAtDesc());
        return "admin/sales-report";
    }
}
