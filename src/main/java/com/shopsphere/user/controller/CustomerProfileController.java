package com.shopsphere.user.controller;

import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.dto.AddressDto;
import com.shopsphere.user.dto.ProfileUpdateDto;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.service.AddressService;
import com.shopsphere.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/profile")
public class CustomerProfileController {

    private final UserService userService;
    private final AddressService addressService;
    private final SecurityUtils securityUtils;

    public CustomerProfileController(UserService userService, AddressService addressService, SecurityUtils securityUtils) {
        this.userService = userService;
        this.addressService = addressService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public String showProfilePage(Model model) {
        User user = securityUtils.getRequiredCurrentUser();

        if (!model.containsAttribute("profileDto")) {
            model.addAttribute("profileDto", new ProfileUpdateDto(user.getFullName(), user.getMobile()));
        }
        if (!model.containsAttribute("addressDto")) {
            model.addAttribute("addressDto", new AddressDto());
        }

        model.addAttribute("currentUser", user);
        model.addAttribute("addresses", addressService.getCustomerAddresses(user.getId()));

        return "customer/profile";
    }

    @PostMapping("/update")
    public String handleProfileUpdate(@Valid @ModelAttribute("profileDto") ProfileUpdateDto profileDto,
                                      BindingResult bindingResult,
                                      RedirectAttributes redirectAttributes,
                                      Model model) {
        User user = securityUtils.getRequiredCurrentUser();

        if (bindingResult.hasErrors()) {
            model.addAttribute("currentUser", user);
            model.addAttribute("addresses", addressService.getCustomerAddresses(user.getId()));
            model.addAttribute("addressDto", new AddressDto());
            return "customer/profile";
        }

        try {
            userService.updateProfile(user.getId(), profileDto);
            redirectAttributes.addFlashAttribute("successMessage", "Profile information updated successfully.");
            return "redirect:/customer/profile";
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("duplicateMobile", ex.getMessage());
            model.addAttribute("currentUser", user);
            model.addAttribute("addresses", addressService.getCustomerAddresses(user.getId()));
            model.addAttribute("addressDto", new AddressDto());
            return "customer/profile";
        }
    }

    @PostMapping("/addresses/add")
    public String handleAddAddress(@Valid @ModelAttribute("addressDto") AddressDto addressDto,
                                   BindingResult bindingResult,
                                   RedirectAttributes redirectAttributes,
                                   Model model) {
        User user = securityUtils.getRequiredCurrentUser();

        if (bindingResult.hasErrors()) {
            model.addAttribute("currentUser", user);
            model.addAttribute("addresses", addressService.getCustomerAddresses(user.getId()));
            model.addAttribute("profileDto", new ProfileUpdateDto(user.getFullName(), user.getMobile()));
            return "customer/profile";
        }

        addressService.addAddress(user, addressDto);
        redirectAttributes.addFlashAttribute("successMessage", "Delivery address added successfully.");
        return "redirect:/customer/profile";
    }
}
