
package edu.jsp.ecommerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edu.jsp.ecommerce.request.ProductReviewRequest;
import edu.jsp.ecommerce.response.ApiResponse;
import edu.jsp.ecommerce.response.ProductReviewResponse;
import edu.jsp.ecommerce.service.ProductReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = {
	    "http://localhost:5173",
	    "https://essence-ecommerce-frontend.vercel.app"
	})
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    // Public: customers can view product reviews.
    @GetMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<List<ProductReviewResponse>>> getProductReviews(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        productReviewService.getProductReviews(productId),
                        "Product reviews fetched successfully"));
    }

    // Seller: add a review to their own product.
    @PostMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<ProductReviewResponse>> addReview(
            @PathVariable Long productId,
            @RequestParam String email,
            @Valid @RequestBody ProductReviewRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        productReviewService.addReview(
                                productId, request, email),
                        "Product review added successfully"));
    }

    // Seller: update their own review.
    @PutMapping("/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<ProductReviewResponse>> updateReview(
            @PathVariable Long reviewId,
            @RequestParam String email,
            @Valid @RequestBody ProductReviewRequest request) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        productReviewService.updateReview(
                                reviewId, request, email),
                        "Product review updated successfully"));
    }

    // Seller: delete their own review.
    @DeleteMapping("/reviews/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable Long reviewId,
            @RequestParam String email) {

        productReviewService.deleteReview(reviewId, email);

        return ResponseEntity.ok(
                ApiResponse.success(
                        null,
                        "Product review deleted successfully"));
    }
}
