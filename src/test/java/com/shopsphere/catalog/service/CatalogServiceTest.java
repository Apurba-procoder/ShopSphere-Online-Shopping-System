package com.shopsphere.catalog.service;

import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    @DisplayName("Search catalog by keyword, price range, and category with pagination")
    void testSearchCatalog() {
        Product p = new Product();
        p.setId(1L);
        p.setName("Wireless Noise-Canceling Headphones");
        p.setPrice(new BigDecimal("15000.00"));
        p.setStatus(Product.ProductStatus.ACTIVE);

        Page<Product> expectedPage = new PageImpl<>(List.of(p));

        when(productRepository.searchActiveProducts(
                eq(1L), eq("Headphones"), eq(new BigDecimal("5000.00")), eq(new BigDecimal("20000.00")), any(Pageable.class)
        )).thenReturn(expectedPage);

        Page<Product> result = catalogService.searchCatalog(
                1L, "Headphones", new BigDecimal("5000.00"), new BigDecimal("20000.00"), "price_asc", 0
        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals("Wireless Noise-Canceling Headphones", result.getContent().get(0).getName());
    }

    @Test
    @DisplayName("Retrieve active product details by ID")
    void testGetActiveProductById() {
        Product p = new Product();
        p.setId(5L);
        p.setStatus(Product.ProductStatus.ACTIVE);

        when(productRepository.findById(5L)).thenReturn(Optional.of(p));

        Optional<Product> found = catalogService.getActiveProductById(5L);
        assertTrue(found.isPresent());
        assertEquals(5L, found.get().getId());
    }

    @Test
    @DisplayName("Pending or rejected product is hidden from public active catalog view")
    void testGetInactiveProductReturnsEmpty() {
        Product p = new Product();
        p.setId(6L);
        p.setStatus(Product.ProductStatus.PENDING_APPROVAL);

        when(productRepository.findById(6L)).thenReturn(Optional.of(p));

        Optional<Product> found = catalogService.getActiveProductById(6L);
        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("Quantity validator respects available stock and 10 unit max threshold")
    void testValidateRequestedQuantity() {
        Product p = new Product();
        Inventory inv = new Inventory();
        inv.setAvailableQty(5);
        p.setInventory(inv);

        assertEquals(3, catalogService.validateRequestedQuantity(p, 3));

        assertThrows(IllegalArgumentException.class, () ->
                catalogService.validateRequestedQuantity(p, 6));

        assertThrows(IllegalArgumentException.class, () ->
                catalogService.validateRequestedQuantity(p, 0));
    }
}
