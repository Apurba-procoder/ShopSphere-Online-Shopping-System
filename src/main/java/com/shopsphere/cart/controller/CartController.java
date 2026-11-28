package com.shopsphere.cart.controller;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.service.CartService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/customer/cart")
public class CartController {

    private final CartService cartService;
    private final SecurityUtils securityUtils;

    public CartController(CartService cartService, SecurityUtils securityUtils) {
        this.cartService = cartService;
        this.securityUtils = securityUtils;
    }

    // FR-CW-02, FR-CW-06: View cart with server-side totals & stock warnings
    @GetMapping
    public String showCart(Model model, HttpSession session) {
        User customer = securityUtils.getRequiredCurrentUser();
        Cart cart = cartService.getOrCreateCart(customer);
        BigDecimal subtotal = cartService.calculateSubtotal(cart);

        session.setAttribute("cartCount", cart.getItems().size());

        model.addAttribute("cart", cart);
        model.addAttribute("subtotal", subtotal);
        return "customer/cart";
    }

    // FR-CW-01: Add item to cart
    @PostMapping("/add")
    public String addToCart(@RequestParam("productId") Long productId,
                            @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                            RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            cartService.addToCart(customer, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Item added to cart.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/cart";
    }

    // FR-CW-03: Update item quantity
    @PostMapping("/update")
    public String updateQuantity(@RequestParam("cartItemId") Long cartItemId,
                                 @RequestParam("quantity") int quantity,
                                 RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            cartService.updateQuantity(customer, cartItemId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Cart updated.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/cart";
    }

    // FR-CW-04: Remove item
    @PostMapping("/remove")
    public String removeItem(@RequestParam("cartItemId") Long cartItemId,
                             RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            cartService.removeItem(customer, cartItemId);
            redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/cart";
    }
}
