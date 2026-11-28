package com.shopsphere.cart.service;

import com.shopsphere.cart.entity.WishlistItem;
import com.shopsphere.cart.repository.WishlistRepository;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;

    public WishlistService(WishlistRepository wishlistRepository, ProductRepository productRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
    }

    public List<WishlistItem> getCustomerWishlist(Long customerId) {
        return wishlistRepository.findByCustomerIdOrderByAddedAtDesc(customerId);
    }

    // FR-CW-08: Add to wishlist and prevent duplicates
    @Transactional
    public void addToWishlist(User customer, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (wishlistRepository.existsByCustomerIdAndProductId(customer.getId(), product.getId())) {
            throw new IllegalArgumentException("Product is already in your wishlist");
        }

        WishlistItem item = new WishlistItem(customer, product);
        wishlistRepository.save(item);
    }

    // FR-CW-09: Remove from wishlist
    @Transactional
    public void removeFromWishlist(User customer, Long productId) {
        wishlistRepository.deleteByCustomerIdAndProductId(customer.getId(), productId);
    }

    // Move item from wishlist to cart
    @Transactional
    public void moveToCart(User customer, Long productId, CartService cartService) {
        cartService.addToCart(customer, productId, 1);
        removeFromWishlist(customer, productId);
    }
}
