
package edu.jsp.ecommerce.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.jsp.ecommerce.entity.Category;
import edu.jsp.ecommerce.repository.CategoryRepository;
import edu.jsp.ecommerce.response.ApiResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@CrossOrigin(origins = {
	    "http://localhost:5173",
	    "https://essence-ecommerce-frontend.vercel.app"
	})
public class CategoryController {

    private final CategoryRepository categoryRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryOption>>> getAllCategories() {

        List<CategoryOption> categories = categoryRepository.findAll()
                .stream()
                .filter(Category::isActive)
                .map(category -> new CategoryOption(
                        category.getId(),
                        category.getName(),
                        category.getParent() != null
                                ? category.getParent().getId()
                                : null
                ))
                .toList();

        return ResponseEntity.ok(
                ApiResponse.success(categories, "Categories fetched successfully")
        );
    }

    public record CategoryOption(Long id, String name, Long parentId) {
    }
}
