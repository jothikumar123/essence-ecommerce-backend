
package edu.jsp.ecommerce.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.jsp.ecommerce.entity.ProductReview;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    List<ProductReview> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<ProductReview> findByProductIdAndSellerIdOrderByCreatedAtDesc(
            Long productId, Long sellerId);

    long countByProductId(Long productId);
}
