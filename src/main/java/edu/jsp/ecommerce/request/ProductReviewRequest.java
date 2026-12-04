
package edu.jsp.ecommerce.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductReviewRequest {

    @NotBlank(message = "Reviewer name is required")
    @Size(max = 150, message = "Reviewer name cannot exceed 150 characters")
    private String reviewerName;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating cannot exceed 5")
    private Integer rating;

    @NotBlank(message = "Review title is required")
    @Size(max = 200, message = "Review title cannot exceed 200 characters")
    private String reviewTitle;

    @NotBlank(message = "Review text is required")
    private String reviewText;
}
