package com.shopsphere.order.service;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.entity.CartItem;
import com.shopsphere.cart.repository.CartRepository;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.entity.UserAddress;
import com.shopsphere.user.repository.UserAddressRepository;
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
class CheckoutServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private UserAddressRepository addressRepository;

    @InjectMocks
    private CheckoutService checkoutService;

    private User customer;
    private User seller;
    private UserAddress address;
    private Product product;
    private Inventory inventory;
    private Cart cart;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);

        seller = new User();
        seller.setId(2L);

        address = new UserAddress();
        address.setId(10L);
        address.setUser(customer);
        address.setRecipientName("John Doe");
        address.setPhone("9876543210");
        address.setAddressLine1("Sector V");
        address.setCity("Kolkata");
        address.setState("WB");
        address.setPostalCode("700091");
        address.setCountry("India");

        product = new Product();
        product.setId(100L);
        product.setName("Gaming Keyboard");
        product.setSku("SKU-KEY-1");
        product.setPrice(new BigDecimal("1500.00"));
        product.setSeller(seller);

        inventory = new Inventory();
        inventory.setAvailableQty(10);
        inventory.setReservedQty(0);
        product.setInventory(inventory);

        cart = new Cart(customer);
        cart.setId(50L);
        cart.setItems(new ArrayList<>());
    }

    @Test
    @DisplayName("Empty cart is rejected at checkout")
    void testEmptyCartCheckoutFails() {
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                checkoutService.validateAndGetCheckoutCart(customer));

        assertTrue(ex.getMessage().contains("Cart is empty"));
    }

    @Test
    @DisplayName("Checkout fails when cart quantity exceeds current available stock")
    void testInsufficientStockFails() {
        inventory.setAvailableQty(2);
        cart.getItems().add(new CartItem(cart, product, 5));

        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                checkoutService.validateAndGetCheckoutCart(customer));

        assertTrue(ex.getMessage().contains("Insufficient stock"));
    }

    @Test
    @DisplayName("Delivery calculation: Rs 49 standard fee for orders < 999 and free above 999")
    void testShippingFeeRules() {
        assertEquals(new BigDecimal("49.00"), checkoutService.calculateShippingFee(new BigDecimal("500.00")));
        assertEquals(BigDecimal.ZERO, checkoutService.calculateShippingFee(new BigDecimal("999.00")));
        assertEquals(BigDecimal.ZERO, checkoutService.calculateShippingFee(new BigDecimal("1500.00")));
    }

    @Test
    @DisplayName("Place order reserves inventory atomically and captures address and price snapshot")
    void testPlaceOrderSuccess() {
        cart.getItems().add(new CartItem(cart, product, 2));

        when(addressRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(address));
        when(cartRepository.findByCustomerId(1L)).thenReturn(Optional.of(cart));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = checkoutService.placeOrder(customer, 10L);

        assertNotNull(order);
        assertTrue(order.getOrderNo().startsWith("ORD-"));
        assertEquals(Order.OrderStatus.PAYMENT_PENDING, order.getOrderStatus());
        assertEquals(Order.PaymentStatus.PENDING, order.getPaymentStatus());
        assertEquals(new BigDecimal("3000.00"), order.getSubtotal());
        assertEquals(BigDecimal.ZERO, order.getShippingFee()); // Subtotal >= 999
        assertEquals(new BigDecimal("3000.00"), order.getTotalAmount());

        // Verify stock reservation (availableQty decreased, reservedQty increased)
        assertEquals(8, inventory.getAvailableQty());
        assertEquals(2, inventory.getReservedQty());
        verify(inventoryRepository).save(inventory);
        verify(orderRepository).save(any(Order.class));
    }
}
