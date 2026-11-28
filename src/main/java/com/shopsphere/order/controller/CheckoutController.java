package com.shopsphere.order.controller;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.service.CartService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.service.CheckoutService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.dto.AddressDto;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.entity.UserAddress;
import com.shopsphere.user.service.AddressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/customer/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final CartService cartService;
    private final AddressService addressService;
    private final SecurityUtils securityUtils;

    public CheckoutController(CheckoutService checkoutService,
                              CartService cartService,
                              AddressService addressService,
                              SecurityUtils securityUtils) {
        this.checkoutService = checkoutService;
        this.cartService = cartService;
        this.addressService = addressService;
        this.securityUtils = securityUtils;
    }

    // FR-OM-01: Guard checkout entry & display review
    @GetMapping
    public String showCheckout(Model model, RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();

        try {
            Cart cart = checkoutService.validateAndGetCheckoutCart(customer);
            List<UserAddress> addresses = addressService.getCustomerAddresses(customer.getId());

            BigDecimal subtotal = cartService.calculateSubtotal(cart);
            BigDecimal shippingFee = checkoutService.calculateShippingFee(subtotal);
            BigDecimal total = subtotal.add(shippingFee);

            model.addAttribute("cart", cart);
            model.addAttribute("addresses", addresses);
            model.addAttribute("subtotal", subtotal);
            model.addAttribute("shippingFee", shippingFee);
            model.addAttribute("total", total);
            model.addAttribute("addressDto", new AddressDto());

            return "customer/checkout";
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/cart";
        }
    }

    // FR-OM-06 & FR-OM-09: Place order and hand off to Payment Management (Process 5)
    @PostMapping("/place")
    public String placeOrder(@RequestParam("addressId") Long addressId,
                             RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            Order order = checkoutService.placeOrder(customer, addressId);
            return "redirect:/payment/" + order.getOrderNo();
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/checkout";
        }
    }
}
