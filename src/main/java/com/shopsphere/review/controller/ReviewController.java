package com.shopsphere.review.controller;

import com.shopsphere.review.service.ReviewService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final SecurityUtils securityUtils;

    public ReviewController(ReviewService reviewService, SecurityUtils securityUtils) {
        this.reviewService = reviewService;
        this.securityUtils = securityUtils;
    }

    // FR-RF-01: Submit review
    @PostMapping("/submit")
    public String submitReview(@RequestParam("orderItemId") Long orderItemId,
                               @RequestParam("rating") int rating,
                               @RequestParam(value = "reviewText", required = false) String reviewText,
                               RedirectAttributes redirectAttributes) {
        User customer = securityUtils.getRequiredCurrentUser();
        try {
            reviewService.submitReview(customer, orderItemId, rating, reviewText);
            redirectAttributes.addFlashAttribute("successMessage", "Thank you! Your verified review has been published.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/orders";
    }
}
