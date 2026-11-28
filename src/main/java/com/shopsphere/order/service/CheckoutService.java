package com.shopsphere.order.service;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.entity.CartItem;
import com.shopsphere.cart.repository.CartRepository;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.entity.UserAddress;
import com.shopsphere.user.repository.UserAddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final UserAddressRepository addressRepository;

    public CheckoutService(CartRepository cartRepository,
                           OrderRepository orderRepository,
                           InventoryRepository inventoryRepository,
                           UserAddressRepository addressRepository) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.inventoryRepository = inventoryRepository;
        this.addressRepository = addressRepository;
    }

    // FR-OM-01: Guard checkout entry (must have non-empty cart)
    public Cart validateAndGetCheckoutCart(User customer) {
        Cart cart = cartRepository.findByCustomerId(customer.getId())
                .orElseThrow(() -> new IllegalStateException("Cart is empty. Please add items before checkout."));

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new IllegalStateException("Cart is empty. Please add items before checkout.");
        }

        // FR-OM-04: Verify available stock covers every cart line
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            Inventory inv = product.getInventory();
            if (inv == null || inv.getAvailableQty() < item.getQuantity()) {
                throw new IllegalStateException("Insufficient stock for item: " + product.getName() + 
                        " (Available: " + (inv != null ? inv.getAvailableQty() : 0) + ")");
            }
        }

        return cart;
    }

    // FR-OM-05: Calculate payable total (Rs 49 standard fee; waived if subtotal >= Rs 999.00)
    public BigDecimal calculateShippingFee(BigDecimal subtotal) {
        if (subtotal.compareTo(new BigDecimal("999.00")) >= 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal("49.00");
    }

    // FR-OM-06, 07, 08: Atomic Order & Stock Reservation
    @Transactional
    public Order placeOrder(User customer, Long addressId) {
        // FR-OM-02: Require verified delivery address belonging to customer
        UserAddress address = addressRepository.findByIdAndUserId(addressId, customer.getId())
                .orElseThrow(() -> new IllegalArgumentException("Invalid delivery address selected"));

        Cart cart = validateAndGetCheckoutCart(customer);

        // FR-OM-03: Reload latest prices from DB
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            BigDecimal lineTotal = item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal shippingFee = calculateShippingFee(subtotal);
        BigDecimal totalAmount = subtotal.add(shippingFee);

        // FR-OM-06: Create order with unique public order number
        String orderNo = "ORD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setCustomer(customer);
        order.setSubtotal(subtotal);
        order.setShippingFee(shippingFee);
        order.setTotalAmount(totalAmount);
        order.setOrderStatus(Order.OrderStatus.PAYMENT_PENDING);
        order.setPaymentStatus(Order.PaymentStatus.PENDING);

        // Address snapshot (FR-OM-07)
        String addressSnapshot = String.format("%s, Phone: %s, %s%s, %s, %s - %s, %s",
                address.getRecipientName(),
                address.getPhone(),
                address.getAddressLine1(),
                address.getAddressLine2() != null ? ", " + address.getAddressLine2() : "",
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountry());
        order.setShippingAddressSnapshot(addressSnapshot);

        // FR-OM-07: Item snapshots and FR-OM-08: Stock reservation
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            Inventory inventory = product.getInventory();

            // Reserve stock atomically (FR-OM-08)
            inventory.setAvailableQty(inventory.getAvailableQty() - cartItem.getQuantity());
            inventory.setReservedQty(inventory.getReservedQty() + cartItem.getQuantity());
            inventory.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inventory);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setSeller(product.getSeller());
            orderItem.setProductNameSnapshot(product.getName());
            orderItem.setSkuSnapshot(product.getSku());
            orderItem.setUnitPriceSnapshot(product.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));

            order.getItems().add(orderItem);
        }

        return orderRepository.save(order);
    }
}
