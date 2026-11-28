package com.shopsphere.review.repository;

import com.shopsphere.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, Review.ReviewStatus status);
    List<Review> findAllByOrderByCreatedAtDesc();
    Optional<Review> findByOrderItemId(Long orderItemId);
    boolean existsByCustomerIdAndOrderItemId(Long customerId, Long orderItemId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId AND r.status = 'PUBLISHED'")
    Double getAverageRatingForProduct(@Param("productId") Long productId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId AND r.status = 'PUBLISHED'")
    Long getReviewCountForProduct(@Param("productId") Long productId);
}
