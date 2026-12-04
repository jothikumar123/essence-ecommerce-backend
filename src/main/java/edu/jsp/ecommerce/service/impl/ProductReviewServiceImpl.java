
package edu.jsp.ecommerce.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.jsp.ecommerce.entity.Product;
import edu.jsp.ecommerce.entity.ProductReview;
import edu.jsp.ecommerce.entity.Seller;
import edu.jsp.ecommerce.entity.User;
import edu.jsp.ecommerce.enums.Role;
import edu.jsp.ecommerce.exeception.BadRequestException;
import edu.jsp.ecommerce.exeception.ResourceNotFoundException;
import edu.jsp.ecommerce.repository.ProductRepository;
import edu.jsp.ecommerce.repository.ProductReviewRepository;
import edu.jsp.ecommerce.repository.SellerRepository;
import edu.jsp.ecommerce.repository.UserRepository;
import edu.jsp.ecommerce.request.ProductReviewRequest;
import edu.jsp.ecommerce.response.ProductReviewResponse;
import edu.jsp.ecommerce.service.ProductReviewService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductReviewServiceImpl implements ProductReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ProductReviewResponse> getProductReviews(Long productId) {

        Product product = findProduct(productId);

        if (!product.isActive()) {
            throw new ResourceNotFoundException("Product not found");
        }

        return reviewRepository
                .findByProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public ProductReviewResponse addReview(
            Long productId,
            ProductReviewRequest request,
            String sellerEmail) {

        Seller seller = getSeller(sellerEmail);
        Product product = findProduct(productId);

        if (!product.isActive()) {
            throw new BadRequestException("Cannot add review to an inactive product");
        }

        verifyProductOwnership(product, seller);

        ProductReview review = ProductReview.builder()
                .product(product)
                .seller(seller)
                .reviewerName(request.getReviewerName().trim())
                .rating(request.getRating())
                .reviewTitle(request.getReviewTitle().trim())
                .reviewText(request.getReviewText().trim())
                .build();

        ProductReview savedReview = reviewRepository.save(review);

        updateProductRating(product);

        return mapToResponse(savedReview);
    }

    @Override
    public ProductReviewResponse updateReview(
            Long reviewId,
            ProductReviewRequest request,
            String sellerEmail) {

        Seller seller = getSeller(sellerEmail);
        ProductReview review = findReview(reviewId);

        verifyReviewOwnership(review, seller);

        review.setReviewerName(request.getReviewerName().trim());
        review.setRating(request.getRating());
        review.setReviewTitle(request.getReviewTitle().trim());
        review.setReviewText(request.getReviewText().trim());

        ProductReview updatedReview = reviewRepository.save(review);

        updateProductRating(review.getProduct());

        return mapToResponse(updatedReview);
    }

    @Override
    public void deleteReview(Long reviewId, String sellerEmail) {

        Seller seller = getSeller(sellerEmail);
        ProductReview review = findReview(reviewId);

        verifyReviewOwnership(review, seller);

        Product product = review.getProduct();

        reviewRepository.delete(review);

        updateProductRating(product);
    }

    private Seller getSeller(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found: " + email));

        boolean isSellerOrAdmin = user.getRoles().stream()
                .anyMatch(role ->
                        role.getName() == Role.ROLE_SELLER
                        || role.getName() == Role.ROLE_ADMIN);

        if (!isSellerOrAdmin) {
            throw new BadRequestException("Only sellers can manage product reviews");
        }

        return sellerRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Seller not found"));
    }

    private void verifyProductOwnership(Product product, Seller seller) {

        if (product.getSeller() == null
                || !product.getSeller().getId().equals(seller.getId())) {

            throw new BadRequestException(
                    "You can manage reviews only for your own products");
        }
    }

    private void verifyReviewOwnership(ProductReview review, Seller seller) {

        if (!review.getSeller().getId().equals(seller.getId())) {
            throw new BadRequestException(
                    "You can manage only reviews created by your seller account");
        }

        verifyProductOwnership(review.getProduct(), seller);
    }

    private Product findProduct(Long productId) {

        return productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));
    }

    private ProductReview findReview(Long reviewId) {

        return reviewRepository.findById(reviewId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product review not found"));
    }

    private void updateProductRating(Product product) {

        List<ProductReview> reviews =
                reviewRepository.findByProductIdOrderByCreatedAtDesc(product.getId());

        int totalReviews = reviews.size();

        double averageRating = totalReviews == 0
                ? 0.0
                : reviews.stream()
                        .mapToInt(ProductReview::getRating)
                        .average()
                        .orElse(0.0);

        product.setAverageRating(
                Math.round(averageRating * 100.0) / 100.0);

        product.setTotalReviews(totalReviews);

        productRepository.save(product);
    }

    private ProductReviewResponse mapToResponse(ProductReview review) {

        return ProductReviewResponse.builder()
                .id(review.getId())
                .productId(review.getProduct().getId())
                .reviewerName(review.getReviewerName())
                .rating(review.getRating())
                .reviewTitle(review.getReviewTitle())
                .reviewText(review.getReviewText())
                .sellerName(review.getSeller().getBusinessName())
                .reviewSource("SELLER_PROVIDED")
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }
}
