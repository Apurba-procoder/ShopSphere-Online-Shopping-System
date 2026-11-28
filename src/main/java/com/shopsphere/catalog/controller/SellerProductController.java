package com.shopsphere.catalog.controller;

import com.shopsphere.catalog.dto.ProductFormDto;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.service.CatalogService;
import com.shopsphere.catalog.service.FileUploadService;
import com.shopsphere.catalog.service.SellerProductService;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.service.OrderService;
import com.shopsphere.security.SecurityUtils;
import com.shopsphere.user.entity.User;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/seller")
public class SellerProductController {

    private final SellerProductService sellerProductService;
    private final CatalogService catalogService;
    private final FileUploadService fileUploadService;
    private final OrderService orderService;
    private final SecurityUtils securityUtils;

    public SellerProductController(SellerProductService sellerProductService,
                                   CatalogService catalogService,
                                   FileUploadService fileUploadService,
                                   OrderService orderService,
                                   SecurityUtils securityUtils) {
        this.sellerProductService = sellerProductService;
        this.catalogService = catalogService;
        this.fileUploadService = fileUploadService;
        this.orderService = orderService;
        this.securityUtils = securityUtils;
    }

    // FR-SELL-01: Seller dashboard
    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        User seller = securityUtils.getRequiredCurrentUser();
        List<Product> products = sellerProductService.getSellerProducts(seller.getId());

        long activeCount = products.stream().filter(p -> p.getStatus() == Product.ProductStatus.ACTIVE).count();
        long pendingCount = products.stream().filter(p -> p.getStatus() == Product.ProductStatus.PENDING_APPROVAL).count();

        model.addAttribute("seller", seller);
        model.addAttribute("products", products);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("pendingCount", pendingCount);

        List<Order> sellerOrders = orderService.getOrdersForSeller(seller.getId());
        model.addAttribute("recentOrders", sellerOrders.stream().limit(5).toList());
        model.addAttribute("totalOrdersCount", sellerOrders.size());

        return "seller/dashboard";
    }

    // FR-SELL-03: View orders containing seller's items
    @GetMapping("/orders")
    public String showSellerOrders(Model model) {
        User seller = securityUtils.getRequiredCurrentUser();
        List<Order> orders = orderService.getOrdersForSeller(seller.getId());
        model.addAttribute("seller", seller);
        model.addAttribute("orders", orders);
        return "seller/orders";
    }

    // FR-PIM-14: Listing status page
    @GetMapping("/products")
    public String showProductsList(Model model) {
        User seller = securityUtils.getRequiredCurrentUser();
        model.addAttribute("products", sellerProductService.getSellerProducts(seller.getId()));
        return "seller/product-list";
    }

    // Form to create product listing (FR-PIM-12)
    @GetMapping("/products/new")
    public String showCreateForm(Model model) {
        if (!model.containsAttribute("productDto")) {
            model.addAttribute("productDto", new ProductFormDto());
        }
        model.addAttribute("categories", catalogService.getActiveCategories());
        model.addAttribute("isEdit", false);
        return "seller/product-form";
    }

    // Save product listing (FR-PIM-12, FR-PIM-13)
    @PostMapping("/products/save")
    public String createProduct(@Valid @ModelAttribute("productDto") ProductFormDto productDto,
                                BindingResult bindingResult,
                                @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User seller = securityUtils.getRequiredCurrentUser();

        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", catalogService.getActiveCategories());
            model.addAttribute("isEdit", false);
            return "seller/product-form";
        }

        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String uploadedPath = fileUploadService.storeProductImage(imageFile);
                if (uploadedPath != null) {
                    productDto.setMainImageUrl(uploadedPath);
                }
            }

            sellerProductService.createListing(seller, productDto);
            redirectAttributes.addFlashAttribute("successMessage", 
                    "Product submitted! It is now in PENDING_APPROVAL status awaiting administrator review.");
            return "redirect:/seller/products";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/seller/products/new";
        }
    }

    // Edit product listing form (FR-PIM-15)
    @GetMapping("/products/{id}/edit")
    public String showEditForm(@PathVariable("id") Long productId, Model model) {
        User seller = securityUtils.getRequiredCurrentUser();
        Product product = sellerProductService.getSellerProduct(seller.getId(), productId)
                .orElse(null);

        if (product == null) {
            return "error/404";
        }

        ProductFormDto dto = new ProductFormDto();
        dto.setId(product.getId());
        dto.setSku(product.getSku());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setCategoryId(product.getCategory().getId());
        dto.setBrand(product.getBrand());
        dto.setPrice(product.getPrice());
        dto.setMainImageUrl(product.getMainImageUrl());
        if (product.getInventory() != null) {
            dto.setStockQuantity(product.getInventory().getAvailableQty());
        }

        model.addAttribute("productDto", dto);
        model.addAttribute("categories", catalogService.getActiveCategories());
        model.addAttribute("isEdit", true);
        return "seller/product-form";
    }

    // Update product listing (FR-PIM-15, FR-PIM-16)
    @PostMapping("/products/{id}/edit")
    public String updateProduct(@PathVariable("id") Long productId,
                                @Valid @ModelAttribute("productDto") ProductFormDto productDto,
                                BindingResult bindingResult,
                                @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        User seller = securityUtils.getRequiredCurrentUser();

        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", catalogService.getActiveCategories());
            model.addAttribute("isEdit", true);
            return "seller/product-form";
        }

        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String uploadedPath = fileUploadService.storeProductImage(imageFile);
                if (uploadedPath != null) {
                    productDto.setMainImageUrl(uploadedPath);
                }
            }

            sellerProductService.updateListing(seller, productId, productDto);
            redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully.");
            return "redirect:/seller/products";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/seller/products/" + productId + "/edit";
        }
    }

    // FR-PIM-17 & 18: Update stock quantity
    @PostMapping("/products/{id}/stock")
    public String updateStock(@PathVariable("id") Long productId,
                              @RequestParam("availableStock") int availableStock,
                              RedirectAttributes redirectAttributes) {
        User seller = securityUtils.getRequiredCurrentUser();
        try {
            sellerProductService.updateStock(seller, productId, availableStock);
            redirectAttributes.addFlashAttribute("successMessage", "Inventory stock updated successfully.");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/seller/products";
    }
}
