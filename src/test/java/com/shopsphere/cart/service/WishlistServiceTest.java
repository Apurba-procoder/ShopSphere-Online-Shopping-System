package com.shopsphere.cart.service;

import com.shopsphere.cart.entity.WishlistItem;
import com.shopsphere.cart.repository.WishlistRepository;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartService cartService;

    @InjectMocks
    private WishlistService wishlistService;

    private User customer;
    private Product product;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);

        product = new Product();
        product.setId(10L);
        product.setName("Smart Fitness Watch");
    }

    @Test
    @DisplayName("Add product to wishlist successfully")
    void testAddToWishlistSuccess() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(wishlistRepository.existsByCustomerIdAndProductId(1L, 10L)).thenReturn(false);

        wishlistService.addToWishlist(customer, 10L);

        verify(wishlistRepository).save(any(WishlistItem.class));
    }

    @Test
    @DisplayName("Prevent duplicate items in customer wishlist")
    void testPreventDuplicateInWishlist() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(wishlistRepository.existsByCustomerIdAndProductId(1L, 10L)).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                wishlistService.addToWishlist(customer, 10L));

        assertTrue(ex.getMessage().contains("already in your wishlist"));
    }

    @Test
    @DisplayName("Remove item from wishlist")
    void testRemoveFromWishlist() {
        wishlistService.removeFromWishlist(customer, 10L);

        verify(wishlistRepository).deleteByCustomerIdAndProductId(1L, 10L);
    }

    @Test
    @DisplayName("Move wishlist item to cart adds to cart and removes from wishlist")
    void testMoveToCart() {
        wishlistService.moveToCart(customer, 10L, cartService);

        verify(cartService).addToCart(customer, 10L, 1);
        verify(wishlistRepository).deleteByCustomerIdAndProductId(1L, 10L);
    }
}
