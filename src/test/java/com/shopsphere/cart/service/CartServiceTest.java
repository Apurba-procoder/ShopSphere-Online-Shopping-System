package com.shopsphere.cart.service;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.entity.CartItem;
import com.shopsphere.cart.repository.CartItemRepository;
import com.shopsphere.cart.repository.CartRepository;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.catalog.service.CatalogService;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private CartService cartService;

    private User customer;
    private Product product;
    private Inventory inventory;
    private Cart cart;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);
        customer.setEmail("customer@shopsphere.local");

        product = new Product();
        product.setId(10L);
        product.setName("Noise Cancelling Headphones");
        product.setPrice(new BigDecimal("2999.00"));
        product.setStatus(Product.ProductStatus.ACTIVE);

        inventory = new Inventory();
        inventory.setAvailableQty(15);
        product.setInventory(inventory);

        cart = new Cart(customer);
        cart.setId(100L);
        cart.setItems(new ArrayList<>());
    }

    @Test
    @DisplayName("Add product to cart successfully with quantity validation")
    void testAddToCartSuccess() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdAndProductId(100L, 10L)).thenReturn(Optional.empty());

        cartService.addToCart(customer, 10L, 2);

        verify(catalogService).validateRequestedQuantity(product, 2);
        verify(cartItemRepository).save(any(CartItem.class));
        verify(cartRepository).save(cart);
        assertEquals(1, cart.getItems().size());
    }

    @Test
    @DisplayName("Update cart item quantity checks availability and modifies quantity")
    void testUpdateQuantitySuccess() {
        CartItem item = new CartItem(cart, product, 1);
        item.setId(50L);

        when(cartItemRepository.findById(50L)).thenReturn(Optional.of(item));

        cartService.updateQuantity(customer, 50L, 4);

        verify(catalogService).validateRequestedQuantity(product, 4);
        assertEquals(4, item.getQuantity());
        verify(cartItemRepository).save(item);
    }

    @Test
    @DisplayName("Remove cart item successfully and verify ownership")
    void testRemoveCartItemSuccess() {
        CartItem item = new CartItem(cart, product, 2);
        item.setId(50L);
        cart.getItems().add(item);

        when(cartItemRepository.findById(50L)).thenReturn(Optional.of(item));

        cartService.removeItem(customer, 50L);

        verify(cartItemRepository).delete(item);
        verify(cartRepository).save(cart);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    @DisplayName("Prevent other customers from modifying someone else's cart item")
    void testCartItemSecurityCheck() {
        User otherCustomer = new User();
        otherCustomer.setId(99L);

        CartItem item = new CartItem(cart, product, 1);
        item.setId(50L);

        when(cartItemRepository.findById(50L)).thenReturn(Optional.of(item));

        SecurityException ex = assertThrows(SecurityException.class, () ->
                cartService.updateQuantity(otherCustomer, 50L, 2));

        assertTrue(ex.getMessage().contains("Unauthorized cart modification"));
    }

    @Test
    @DisplayName("Calculate subtotal accurately across multiple cart items")
    void testCalculateSubtotal() {
        Product p2 = new Product();
        p2.setId(20L);
        p2.setPrice(new BigDecimal("500.00"));

        cart.getItems().add(new CartItem(cart, product, 2)); // 2999 * 2 = 5998.00
        cart.getItems().add(new CartItem(cart, p2, 3));      // 500 * 3  = 1500.00

        BigDecimal subtotal = cartService.calculateSubtotal(cart);

        assertEquals(new BigDecimal("7498.00"), subtotal);
    }
}
