package com.shopsphere.cart.controller;

import com.shopsphere.cart.service.WishlistService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;
    private final com.shopsphere.cart.service.CartService cartService;
    private final SecurityUtils securityUtils;

    public WishlistController(WishlistService wishlistService,
                              com.shopsphere.cart.service.CartService cartService,
                              SecurityUtils securityUtils) {
        this.wishlistService = wishlistService;
        this.cartService = cartService;
        this.securityUtils = securityUtils;
    }

    // FR-CW-09: View saved wishlist items
    @GetMapping
    public String showWishlist(Model model) {
        User customer = securityUtils.getRequiredCurrentUser();
        model.addAttribute("wishlistItems", wishlistService.getCustomerWishlist(customer.getId()));
        return "customer/wishlist";
    }

    // FR-CW-08: Add item to wishlist
    @PostMapping("/add")
    public String addToWishlist(@RequestParam("productId") Long productId,
                                RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            wishlistService.addToWishlist(customer, productId);
            redirectAttributes.addFlashAttribute("successMessage", "Item saved to your wishlist.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("warningMessage", ex.getMessage());
        }
        return "redirect:/customer/wishlist";
    }

    // FR-CW-09: Remove item from wishlist
    @PostMapping("/remove")
    public String removeFromWishlist(@RequestParam("productId") Long productId,
                                     RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        wishlistService.removeFromWishlist(customer, productId);
        redirectAttributes.addFlashAttribute("successMessage", "Item removed from wishlist.");
        return "redirect:/customer/wishlist";
    }

    // Move item from wishlist to cart
    @PostMapping("/move-to-cart")
    public String moveToCart(@RequestParam("productId") Long productId,
                             RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            wishlistService.moveToCart(customer, productId, cartService);
            redirectAttributes.addFlashAttribute("successMessage", "Item moved to your cart.");
            return "redirect:/customer/cart";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/wishlist";
        }
    }
}
