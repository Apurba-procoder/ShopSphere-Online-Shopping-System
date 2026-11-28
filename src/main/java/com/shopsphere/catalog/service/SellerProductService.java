package com.shopsphere.catalog.service;

import com.shopsphere.catalog.dto.ProductFormDto;
import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SellerProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryRepository inventoryRepository;

    public SellerProductService(ProductRepository productRepository,
                                CategoryRepository categoryRepository,
                                InventoryRepository inventoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.inventoryRepository = inventoryRepository;
    }

    // FR-SELL-01: Show seller own products
    public List<Product> getSellerProducts(Long sellerId) {
        return productRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
    }

    public Optional<Product> getSellerProduct(Long sellerId, Long productId) {
        return productRepository.findById(productId)
                .filter(p -> p.getSeller().getId().equals(sellerId));
    }

    // FR-PIM-12 & FR-PIM-13: Create listing with PENDING_APPROVAL and validate inputs
    @Transactional
    public Product createListing(User seller, ProductFormDto formDto) {
        String sku = formDto.getSku().trim();
        if (productRepository.existsBySku(sku)) {
            throw new IllegalArgumentException("SKU is already in use (must be globally unique)");
        }
        if (formDto.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero");
        }
        if (formDto.getStockQuantity() < 0) {
            throw new IllegalArgumentException("Initial stock cannot be negative");
        }

        Category category = categoryRepository.findById(formDto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Invalid category selected"));

        Product product = new Product();
        product.setSeller(seller);
        product.setCategory(category);
        product.setSku(sku);
        product.setName(formDto.getName().trim());
        product.setDescription(formDto.getDescription().trim());
        product.setBrand(formDto.getBrand() != null ? formDto.getBrand().trim() : null);
        product.setPrice(formDto.getPrice());
        product.setMainImageUrl(formDto.getMainImageUrl() != null ? formDto.getMainImageUrl().trim() : null);
        product.setStatus(Product.ProductStatus.PENDING_APPROVAL); // Mandatory initial status

        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQty(formDto.getStockQuantity());
        inventory.setReservedQty(0);
        inventory.setReorderLevel(5);

        product.setInventory(inventory);
        return productRepository.save(product);
    }

    // FR-PIM-15 & FR-PIM-16: Edit own listing with tenant security check
    @Transactional
    public Product updateListing(User seller, Long productId, ProductFormDto formDto) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        // FR-PIM-16: Cross-tenant protection
        if (!product.getSeller().getId().equals(seller.getId())) {
            throw new SecurityException("Unauthorized action on another seller's product");
        }

        if (formDto.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero");
        }

        Category category = categoryRepository.findById(formDto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Invalid category selected"));

        product.setCategory(category);
        product.setName(formDto.getName().trim());
        product.setDescription(formDto.getDescription().trim());
        product.setBrand(formDto.getBrand() != null ? formDto.getBrand().trim() : null);
        product.setPrice(formDto.getPrice());
        if (formDto.getMainImageUrl() != null && !formDto.getMainImageUrl().trim().isEmpty()) {
            product.setMainImageUrl(formDto.getMainImageUrl().trim());
        }
        product.setUpdatedAt(LocalDateTime.now());

        if (formDto.getStockQuantity() >= 0 && product.getInventory() != null) {
            product.getInventory().setAvailableQty(formDto.getStockQuantity());
            product.getInventory().setUpdatedAt(LocalDateTime.now());
        }

        return productRepository.save(product);
    }

    // FR-PIM-17 & FR-PIM-18: Update available stock with non-negative validation
    @Transactional
    public void updateStock(User seller, Long productId, int availableStock) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (!product.getSeller().getId().equals(seller.getId())) {
            throw new SecurityException("Unauthorized action on another seller's product");
        }

        if (availableStock < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative");
        }

        Inventory inv = product.getInventory();
        inv.setAvailableQty(availableStock);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepository.save(inv);
    }
}
