package com.shopsphere.catalog.service;

import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class CatalogService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public CatalogService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getActiveCategories() {
        return categoryRepository.findByIsActiveTrueOrderByNameAsc();
    }

    public List<Product> getFeaturedProducts() {
        return productRepository.findTop8ByStatusOrderByCreatedAtDesc(Product.ProductStatus.ACTIVE);
    }

    // FR-PIM-01, 02, 03, 04, 05: Pagination (12 items), Search, Category, Price, Sorting
    public Page<Product> searchCatalog(Long categoryId, String keyword, BigDecimal minPrice, BigDecimal maxPrice,
                                       String sortBy, int pageNumber) {
        // Validate sort whitelist (FR-PIM-05)
        Sort sort;
        if ("price_asc".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.ASC, "price");
        } else if ("price_desc".equalsIgnoreCase(sortBy)) {
            sort = Sort.by(Sort.Direction.DESC, "price");
        } else {
            sort = Sort.by(Sort.Direction.DESC, "createdAt");
        }

        // 12 products per page (FR-PIM-01)
        Pageable pageable = PageRequest.of(Math.max(0, pageNumber), 12, sort);
        return productRepository.searchActiveProducts(categoryId, keyword, minPrice, maxPrice, pageable);
    }

    public Optional<Product> getActiveProductById(Long id) {
        return productRepository.findById(id)
                .filter(p -> p.getStatus() == Product.ProductStatus.ACTIVE);
    }

    // FR-PIM-10: Server-side quantity validator (1 to min(stock, 10))
    public int validateRequestedQuantity(Product product, int requestedQty) {
        if (product == null || product.getInventory() == null) {
            throw new IllegalArgumentException("Product or inventory not found");
        }
        int available = product.getInventory().getAvailableQty();
        if (available <= 0) {
            throw new IllegalArgumentException("Product is out of stock");
        }
        int maxAllowed = Math.min(available, 10);
        if (requestedQty < 1 || requestedQty > maxAllowed) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + maxAllowed);
        }
        return requestedQty;
    }
}
