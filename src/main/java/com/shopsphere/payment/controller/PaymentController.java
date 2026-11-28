package com.shopsphere.payment.controller;

import com.shopsphere.cart.service.CartService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.payment.entity.PaymentTransaction;
import com.shopsphere.payment.service.PaymentService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final SecurityUtils securityUtils;

    public PaymentController(PaymentService paymentService,
                             OrderRepository orderRepository,
                             CartService cartService,
                             SecurityUtils securityUtils) {
        this.paymentService = paymentService;
        this.orderRepository = orderRepository;
        this.cartService = cartService;
        this.securityUtils = securityUtils;
    }

    // FR-PM-01: Render payment screen with mock options and simulation banner
    @GetMapping("/{orderNo}")
    public String showPaymentPage(@PathVariable("orderNo") String orderNo, Model model) {
        User customer = securityUtils.getRequiredCurrentUser();

        try {
            Order order = paymentService.validateOrderForPayment(orderNo, customer);

            model.addAttribute("order", order);
            model.addAttribute("idempotencyKey", UUID.randomUUID().toString());
            model.addAttribute("methods", PaymentTransaction.MockPaymentMethod.values());

            return "payment/checkout-payment";
        } catch (Exception ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/orders";
        }
    }

    // FR-PM-05, 06, 08: Process mock transaction submission
    @PostMapping("/process")
    public String processPayment(@RequestParam("orderNo") String orderNo,
                                 @RequestParam("paymentMethod") PaymentTransaction.MockPaymentMethod paymentMethod,
                                 @RequestParam("idempotencyKey") String idempotencyKey,
                                 @RequestParam(value = "simulationScenario", defaultValue = "SUCCESS") String simulationScenario,
                                 RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        boolean simulateSuccess = "SUCCESS".equalsIgnoreCase(simulationScenario);

        try {
            PaymentTransaction txn = paymentService.executePayment(orderNo, customer, paymentMethod, idempotencyKey, simulateSuccess);

            if (txn.getStatus() == PaymentTransaction.TransactionStatus.SUCCESS) {
                // Clear customer cart (FR-OM-10)
                cartService.clearCart(customer);
                redirectAttributes.addFlashAttribute("successMessage", "Payment authorized successfully! Your order is confirmed.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Payment simulation failed: " + txn.getFailureReason());
            }

            return "redirect:/payment/result/" + txn.getTransactionRef();
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/payment/" + orderNo;
        }
    }

    // Payment Result Page
    @GetMapping("/result/{txnRef}")
    public String showPaymentResult(@PathVariable("txnRef") String txnRef, Model model) {
        User customer = securityUtils.getRequiredCurrentUser();
        PaymentTransaction txn = paymentService.getTransactionByRef(txnRef).orElse(null);
        Order order = null;

        if (txn != null && txn.getOrder() != null && txn.getOrder().getCustomer().getId().equals(customer.getId())) {
            order = txn.getOrder();
        } else {
            order = orderRepository.findAll().stream()
                    .filter(o -> o.getCustomer().getId().equals(customer.getId()))
                    .findFirst()
                    .orElse(null);
        }

        model.addAttribute("txnRef", txnRef);
        model.addAttribute("txn", txn);
        model.addAttribute("order", order);
        return "payment/payment-result";
    }
}
