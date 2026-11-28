package com.shopsphere.catalog.service;

import com.shopsphere.catalog.dto.ProductFormDto;
import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SellerProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private SellerProductService sellerProductService;

    private User seller;
    private User otherSeller;
    private Category category;

    @BeforeEach
    void setUp() {
        seller = new User();
        seller.setId(10L);
        seller.setEmail("seller@shopsphere.local");
        seller.setRole(User.Role.ROLE_SELLER);

        otherSeller = new User();
        otherSeller.setId(20L);
        otherSeller.setEmail("other@shopsphere.local");
        otherSeller.setRole(User.Role.ROLE_SELLER);

        category = new Category("Electronics", "electronics");
        category.setId(1L);
    }

    @Test
    @DisplayName("Seller creates product listing successfully with PENDING_APPROVAL status")
    void testCreateListingSuccess() {
        ProductFormDto form = new ProductFormDto();
        form.setSku("SKU-TEST-001");
        form.setName("Test Wireless Mouse");
        form.setDescription("Ergonomic mouse with silent click");
        form.setCategoryId(1L);
        form.setPrice(new BigDecimal("1299.00"));
        form.setStockQuantity(25);
        form.setBrand("ShopSphere Basics");

        when(productRepository.existsBySku("SKU-TEST-001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = sellerProductService.createListing(seller, form);

        assertNotNull(created);
        assertEquals("SKU-TEST-001", created.getSku());
        assertEquals(Product.ProductStatus.PENDING_APPROVAL, created.getStatus());
        assertEquals(seller, created.getSeller());
        assertNotNull(created.getInventory());
        assertEquals(25, created.getInventory().getAvailableQty());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Prevent duplicate SKU creation")
    void testCreateListingDuplicateSkuFails() {
        ProductFormDto form = new ProductFormDto();
        form.setSku("SKU-DUPLICATE");
        form.setName("Test Product");
        form.setDescription("Test Description");
        form.setCategoryId(1L);
        form.setPrice(new BigDecimal("500.00"));
        form.setStockQuantity(10);

        when(productRepository.existsBySku("SKU-DUPLICATE")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                sellerProductService.createListing(seller, form));
        assertTrue(ex.getMessage().contains("SKU is already in use"));
    }

    @Test
    @DisplayName("Prevent sellers from modifying another seller's products")
    void testCrossTenantModificationBlocked() {
        Product product = new Product();
        product.setId(100L);
        product.setSeller(seller);

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        SecurityException ex = assertThrows(SecurityException.class, () ->
                sellerProductService.updateStock(otherSeller, 100L, 50));

        assertTrue(ex.getMessage().contains("Unauthorized action"));
    }

    @Test
    @DisplayName("Prevent stock quantity from becoming negative")
    void testPreventNegativeStock() {
        Product product = new Product();
        product.setId(100L);
        product.setSeller(seller);

        when(productRepository.findById(100L)).thenReturn(Optional.of(product));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                sellerProductService.updateStock(seller, 100L, -5));

        assertTrue(ex.getMessage().contains("cannot be negative"));
    }
}
