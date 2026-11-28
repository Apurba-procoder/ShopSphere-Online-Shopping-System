package com.shopsphere.delivery.controller;

import com.shopsphere.delivery.entity.Shipment;
import com.shopsphere.delivery.service.DeliveryService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.service.OrderService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer/tracking")
public class TrackingController {

    private final DeliveryService deliveryService;
    private final OrderService orderService;
    private final SecurityUtils securityUtils;

    public TrackingController(DeliveryService deliveryService, OrderService orderService, SecurityUtils securityUtils) {
        this.deliveryService = deliveryService;
        this.orderService = orderService;
        this.securityUtils = securityUtils;
    }

    // FR-DT-06 & FR-DT-07: Show customer shipment timeline with ownership check
    @GetMapping("/{orderNo}")
    public String showTracking(@PathVariable("orderNo") String orderNo, Model model) {
        User customer = securityUtils.getRequiredCurrentUser();

        try {
            Order order = orderService.getCustomerOrderDetail(orderNo, customer.getId());
            Shipment shipment = deliveryService.getShipmentForOrder(order.getId())
                    .orElseThrow(() -> new IllegalArgumentException("No shipment generated yet for this order"));

            model.addAttribute("order", order);
            model.addAttribute("shipment", shipment);
            return "customer/tracking";
        } catch (SecurityException ex) {
            return "error/403";
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/orders";
        }
    }
}
