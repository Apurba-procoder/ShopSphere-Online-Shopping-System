package com.shopsphere.order.controller;

import com.shopsphere.delivery.entity.Shipment;
import com.shopsphere.delivery.service.DeliveryService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.service.OrderService;
import com.shopsphere.review.repository.ReviewRepository;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/customer/orders")
public class CustomerOrderController {

    private final OrderService orderService;
    private final DeliveryService deliveryService;
    private final ReviewRepository reviewRepository;
    private final com.shopsphere.payment.service.PaymentService paymentService;
    private final SecurityUtils securityUtils;

    public CustomerOrderController(OrderService orderService,
                                   DeliveryService deliveryService,
                                   ReviewRepository reviewRepository,
                                   com.shopsphere.payment.service.PaymentService paymentService,
                                   SecurityUtils securityUtils) {
        this.orderService = orderService;
        this.deliveryService = deliveryService;
        this.reviewRepository = reviewRepository;
        this.paymentService = paymentService;
        this.securityUtils = securityUtils;
    }

    // FR-OM-13: List own order history
    @GetMapping
    public String showOrderHistory(Model model) {
        User customer = securityUtils.getRequiredCurrentUser();
        model.addAttribute("orders", orderService.getCustomerOrders(customer.getId()));
        return "customer/orders";
    }

    // FR-OM-14 & FR-OM-15: Show order details with ownership verification
    @GetMapping("/{orderNo}")
    public String showOrderDetail(@PathVariable("orderNo") String orderNo, Model model) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            Order order = orderService.getCustomerOrderDetail(orderNo, customer.getId());
            Optional<Shipment> shipmentOpt = deliveryService.getShipmentForOrder(order.getId());
            var transactions = paymentService.getOrderPaymentHistory(order.getId());

            model.addAttribute("order", order);
            model.addAttribute("shipment", shipmentOpt.orElse(null));
            model.addAttribute("transactions", transactions);
            return "customer/order-detail";
        } catch (SecurityException ex) {
            return "error/403";
        }
    }

    // FR-OM-19: Request cancellation
    @PostMapping("/{orderNo}/cancel")
    public String cancelOrder(@PathVariable("orderNo") String orderNo,
                              @RequestParam(value = "reason", required = false) String reason,
                              RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            orderService.cancelOrder(orderNo, customer, reason);
            redirectAttributes.addFlashAttribute("successMessage", "Order has been cancelled successfully. Stock restored and refund simulated.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/orders/" + orderNo;
    }

    // FR-OM-21: Request return
    @PostMapping("/{orderNo}/return")
    public String requestReturn(@PathVariable("orderNo") String orderNo,
                                @RequestParam("reason") String reason,
                                RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            orderService.requestReturn(orderNo, customer, reason);
            redirectAttributes.addFlashAttribute("successMessage", "Return request submitted. An administrator will review your request.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/orders/" + orderNo;
    }
}
