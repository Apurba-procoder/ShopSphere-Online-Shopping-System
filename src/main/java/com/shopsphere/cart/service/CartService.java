package com.shopsphere.cart.service;

import com.shopsphere.cart.entity.Cart;
import com.shopsphere.cart.entity.CartItem;
import com.shopsphere.cart.repository.CartItemRepository;
import com.shopsphere.cart.repository.CartRepository;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.catalog.service.CatalogService;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CatalogService catalogService;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       CatalogService catalogService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.catalogService = catalogService;
    }

    // FR-CW-07: Cart persistence across sessions
    @Transactional
    public Cart getOrCreateCart(User customer) {
        return cartRepository.findByCustomerId(customer.getId())
                .orElseGet(() -> cartRepository.save(new Cart(customer)));
    }

    // FR-CW-01: Add active in-stock item to cart
    @Transactional
    public void addToCart(User customer, Long productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getStatus() != Product.ProductStatus.ACTIVE) {
            throw new IllegalArgumentException("Product is not available for purchase");
        }

        // Validate quantity (1 to min(stock, 10)) (FR-PIM-10)
        catalogService.validateRequestedQuantity(product, quantity);

        Cart cart = getOrCreateCart(customer);
        Optional<CartItem> existingItemOpt = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());

        if (existingItemOpt.isPresent()) {
            CartItem item = existingItemOpt.get();
            int newQty = item.getQuantity() + quantity;
            int maxStock = product.getInventory() != null ? product.getInventory().getAvailableQty() : 0;
            item.setQuantity(Math.min(newQty, Math.min(maxStock, 10)));
            cartItemRepository.save(item);
        } else {
            CartItem item = new CartItem(cart, product, quantity);
            cart.getItems().add(item);
            cartItemRepository.save(item);
        }

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
    }

    // FR-CW-03: Change cart item quantity
    @Transactional
    public void updateQuantity(User customer, Long cartItemId, int newQuantity) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        // Verify cart ownership
        if (!item.getCart().getCustomer().getId().equals(customer.getId())) {
            throw new SecurityException("Unauthorized cart modification");
        }

        catalogService.validateRequestedQuantity(item.getProduct(), newQuantity);
        item.setQuantity(newQuantity);
        cartItemRepository.save(item);

        item.getCart().setUpdatedAt(LocalDateTime.now());
        cartRepository.save(item.getCart());
    }

    // FR-CW-04: Remove item from cart
    @Transactional
    public void removeItem(User customer, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found"));

        if (!item.getCart().getCustomer().getId().equals(customer.getId())) {
            throw new SecurityException("Unauthorized cart modification");
        }

        Cart cart = item.getCart();
        cart.getItems().remove(item);
        cartItemRepository.delete(item);

        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
    }

    // FR-CW-02: Calculate server-side subtotal
    @Transactional(readOnly = true)
    public BigDecimal calculateSubtotal(Cart cart) {
        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()) {
            return BigDecimal.ZERO;
        }

        return cart.getItems().stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void clearCart(User customer) {
        Cart cart = getOrCreateCart(customer);
        cart.getItems().clear();
        cart.setUpdatedAt(LocalDateTime.now());
        cartRepository.save(cart);
    }
}
