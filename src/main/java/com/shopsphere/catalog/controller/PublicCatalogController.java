package com.shopsphere.catalog.controller;

import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.service.CatalogService;
import com.shopsphere.review.entity.Review;
import com.shopsphere.review.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class PublicCatalogController {

    private final CatalogService catalogService;
    private final ReviewRepository reviewRepository;

    public PublicCatalogController(CatalogService catalogService, ReviewRepository reviewRepository) {
        this.catalogService = catalogService;
        this.reviewRepository = reviewRepository;
    }

    @GetMapping("/")
    public String showHomepage(Model model) {
        model.addAttribute("categories", catalogService.getActiveCategories());
        model.addAttribute("featuredProducts", catalogService.getFeaturedProducts());
        return "index";
    }

    // FR-PIM-01 to FR-PIM-05: Catalogue Browse, Search, Filter, Sort
    @GetMapping("/catalog")
    public String showCatalog(
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @RequestParam(value = "sortBy", required = false, defaultValue = "newest") String sortBy,
            @RequestParam(value = "page", required = false, defaultValue = "0") int page,
            Model model
    ) {
        // Sanitize keyword
        String sanitizedKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;

        // Validation for price range
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            model.addAttribute("warningMessage", "Minimum price cannot be greater than maximum price.");
            BigDecimal temp = minPrice;
            minPrice = maxPrice;
            maxPrice = temp;
        }

        Page<Product> productPage = catalogService.searchCatalog(categoryId, sanitizedKeyword, minPrice, maxPrice, sortBy, page);

        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentPage", productPage.getNumber());
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalItems", productPage.getTotalElements());
        model.addAttribute("categories", catalogService.getActiveCategories());

        // Keep search params in view
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("keyword", sanitizedKeyword);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sortBy", sortBy);

        return "public/catalog";
    }

    // FR-PIM-09: Product details view
    @GetMapping("/product/{id}")
    public String showProductDetail(@PathVariable("id") Long id, Model model) {
        Product product = catalogService.getActiveProductById(id)
                .orElse(null);

        if (product == null) {
            return "error/404";
        }

        List<Review> reviews = reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(id, Review.ReviewStatus.PUBLISHED);
        Double avgRating = reviewRepository.getAverageRatingForProduct(id);
        Long reviewCount = reviewRepository.getReviewCountForProduct(id);

        model.addAttribute("product", product);
        model.addAttribute("reviews", reviews);
        model.addAttribute("avgRating", avgRating != null ? Math.round(avgRating * 10.0) / 10.0 : 0.0);
        model.addAttribute("reviewCount", reviewCount != null ? reviewCount : 0);

        return "public/product-detail";
    }
}
