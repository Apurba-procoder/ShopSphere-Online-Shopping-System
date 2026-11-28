package com.shopsphere.user.controller;

import com.shopsphere.user.dto.RegisterCustomerDto;
import com.shopsphere.user.dto.RegisterSellerDto;
import com.shopsphere.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String showLoginForm(@RequestParam(value = "error", required = false) String error,
                                @RequestParam(value = "logout", required = false) String logout,
                                Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", error);
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "You have been logged out successfully.");
        }
        return "public/login";
    }

    @GetMapping("/register/customer")
    public String showCustomerRegistrationForm(Model model) {
        if (!model.containsAttribute("customerDto")) {
            model.addAttribute("customerDto", new RegisterCustomerDto());
        }
        return "public/register-customer";
    }

    @PostMapping("/register/customer")
    public String handleCustomerRegistration(@Valid @ModelAttribute("customerDto") RegisterCustomerDto customerDto,
                                             BindingResult bindingResult,
                                             RedirectAttributes redirectAttributes) {
        // FR-UM-02: Server-side validation
        if (bindingResult.hasErrors()) {
            return "public/register-customer";
        }

        try {
            // FR-UM-01 & FR-UM-03: Create active customer or reject duplicate
            userService.registerCustomer(customerDto);
            redirectAttributes.addFlashAttribute("successMessage", "Account created successfully! Please sign in.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("duplicateError", ex.getMessage());
            return "public/register-customer";
        }
    }

    @GetMapping("/register/seller")
    public String showSellerRegistrationForm(Model model) {
        if (!model.containsAttribute("sellerDto")) {
            model.addAttribute("sellerDto", new RegisterSellerDto());
        }
        return "public/register-seller";
    }

    @PostMapping("/register/seller")
    public String handleSellerRegistration(@Valid @ModelAttribute("sellerDto") RegisterSellerDto sellerDto,
                                           BindingResult bindingResult,
                                           RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "public/register-seller";
        }

        try {
            // FR-UM-04: Create seller in PENDING_APPROVAL
            userService.registerSeller(sellerDto);
            redirectAttributes.addFlashAttribute("successMessage", 
                    "Seller registration submitted! Your account is pending administrator review before activation.");
            return "redirect:/login";
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("duplicateError", ex.getMessage());
            return "public/register-seller";
        }
    }
}
