
package edu.jsp.ecommerce.service;

import java.util.List;

import edu.jsp.ecommerce.request.ProductReviewRequest;
import edu.jsp.ecommerce.response.ProductReviewResponse;

public interface ProductReviewService {

    List<ProductReviewResponse> getProductReviews(Long productId);

    ProductReviewResponse addReview(
            Long productId,
            ProductReviewRequest request,
            String sellerEmail);

    ProductReviewResponse updateReview(
            Long reviewId,
            ProductReviewRequest request,
            String sellerEmail);

    void deleteReview(Long reviewId, String sellerEmail);
}
