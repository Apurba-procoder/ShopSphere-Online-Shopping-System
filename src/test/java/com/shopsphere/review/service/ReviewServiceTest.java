package com.shopsphere.review.service;

import com.shopsphere.catalog.entity.Product;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.repository.OrderItemRepository;
import com.shopsphere.review.entity.Review;
import com.shopsphere.review.repository.ReviewRepository;
import com.shopsphere.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private ReviewService reviewService;

    private User customer;
    private Order order;
    private OrderItem orderItem;
    private Product product;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);
        customer.setEmail("customer@shopsphere.test");

        product = new Product();
        product.setId(10L);
        product.setName("Wireless Noise Canceling Headphones");

        order = new Order();
        order.setId(20L);
        order.setCustomer(customer);
        order.setOrderStatus(Order.OrderStatus.DELIVERED);

        orderItem = new OrderItem();
        orderItem.setId(30L);
        orderItem.setOrder(order);
        orderItem.setProduct(product);
    }

    @Test
    void submitReview_Success() {
        when(orderItemRepository.findById(30L)).thenReturn(Optional.of(orderItem));
        when(reviewRepository.existsByCustomerIdAndOrderItemId(1L, 30L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        Review review = reviewService.submitReview(customer, 30L, 5, "Outstanding sound clarity!");

        assertThat(review).isNotNull();
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getReviewText()).isEqualTo("Outstanding sound clarity!");
        assertThat(review.getStatus()).isEqualTo(Review.ReviewStatus.PUBLISHED);
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void submitReview_InvalidRatingFails() {
        assertThatThrownBy(() -> reviewService.submitReview(customer, 30L, 6, "Invalid"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rating must be between 1 and 5");

        assertThatThrownBy(() -> reviewService.submitReview(customer, 30L, 0, "Invalid"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rating must be between 1 and 5");
    }

    @Test
    void submitReview_UndeliveredOrderFails() {
        order.setOrderStatus(Order.OrderStatus.SHIPPED);
        when(orderItemRepository.findById(30L)).thenReturn(Optional.of(orderItem));

        assertThatThrownBy(() -> reviewService.submitReview(customer, 30L, 5, "Too early"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DELIVERED");
    }

    @Test
    void submitReview_OtherCustomerOrderFails() {
        User otherCustomer = new User();
        otherCustomer.setId(99L);
        order.setCustomer(otherCustomer);

        when(orderItemRepository.findById(30L)).thenReturn(Optional.of(orderItem));

        assertThatThrownBy(() -> reviewService.submitReview(customer, 30L, 5, "Not mine"))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("Unauthorized review submission");
    }

    @Test
    void submitReview_DuplicateSubmissionFails() {
        when(orderItemRepository.findById(30L)).thenReturn(Optional.of(orderItem));
        when(reviewRepository.existsByCustomerIdAndOrderItemId(1L, 30L)).thenReturn(true);

        assertThatThrownBy(() -> reviewService.submitReview(customer, 30L, 5, "Again"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already reviewed");
    }

    @Test
    void setReviewStatus_Moderation() {
        Review review = new Review();
        review.setId(50L);
        review.setStatus(Review.ReviewStatus.PUBLISHED);

        when(reviewRepository.findById(50L)).thenReturn(Optional.of(review));

        reviewService.setReviewStatus(50L, Review.ReviewStatus.HIDDEN);
        assertThat(review.getStatus()).isEqualTo(Review.ReviewStatus.HIDDEN);
        verify(reviewRepository).save(review);
    }
}
