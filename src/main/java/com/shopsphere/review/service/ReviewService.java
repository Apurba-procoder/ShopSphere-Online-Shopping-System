package com.shopsphere.review.service;

import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderItemRepository;
import com.shopsphere.review.entity.Review;
import com.shopsphere.review.repository.ReviewRepository;
import com.shopsphere.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;

    public ReviewService(ReviewRepository reviewRepository, OrderItemRepository orderItemRepository) {
        this.reviewRepository = reviewRepository;
        this.orderItemRepository = orderItemRepository;
    }

    // FR-RF-01, 02, 03, 04: Submit verified review for purchased and delivered item
    @Transactional
    public Review submitReview(User customer, Long orderItemId, int rating, String text) {
        // FR-RF-03: Validate rating
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars");
        }
        if (text != null && text.length() > 1000) {
            throw new IllegalArgumentException("Review text cannot exceed 1000 characters");
        }

        OrderItem item = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new IllegalArgumentException("Order item not found"));

        // FR-RF-02: Verified purchase check (must belong to customer and order must be DELIVERED)
        if (!item.getOrder().getCustomer().getId().equals(customer.getId())) {
            throw new SecurityException("Unauthorized review submission on another customer's order");
        }
        if (item.getOrder().getOrderStatus() != Order.OrderStatus.DELIVERED) {
            throw new IllegalStateException("Reviews can only be submitted for items that have been DELIVERED");
        }

        // FR-RF-04: Enforce one review per customer per purchased order item
        if (reviewRepository.existsByCustomerIdAndOrderItemId(customer.getId(), orderItemId)) {
            throw new IllegalStateException("You have already reviewed this purchased item");
        }

        Review review = new Review();
        review.setProduct(item.getProduct());
        review.setCustomer(customer);
        review.setOrderItem(item);
        review.setRating(rating);
        review.setReviewText(text != null ? text.trim() : null);
        review.setStatus(Review.ReviewStatus.PUBLISHED);

        return reviewRepository.save(review);
    }

    // FR-RF-08: Admin moderates reviews (hide/restore)
    @Transactional
    public void setReviewStatus(Long reviewId, Review.ReviewStatus status) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found"));
        review.setStatus(status);
        reviewRepository.save(review);
    }

    public List<Review> getAllReviews() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }
}
