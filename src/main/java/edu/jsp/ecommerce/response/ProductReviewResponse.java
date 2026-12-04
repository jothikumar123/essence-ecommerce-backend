
package edu.jsp.ecommerce.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProductReviewResponse {

    private Long id;
    private Long productId;
    private String reviewerName;
    private Integer rating;
    private String reviewTitle;
    private String reviewText;
    private String sellerName;
    private String reviewSource;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
