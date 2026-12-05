
package edu.jsp.ecommerce.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.jsp.ecommerce.entity.Brand;
import edu.jsp.ecommerce.repository.BrandRepository;
import edu.jsp.ecommerce.response.ApiResponse;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/brands")
@RequiredArgsConstructor
@CrossOrigin(origins = {
	    "http://localhost:5173",
	    "https://essence-ecommerce-frontend.vercel.app"
	})
public class BrandController {

    private final BrandRepository brandRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<BrandOption>>> getAllBrands() {

        List<BrandOption> brands = brandRepository.findAll()
                .stream()
                .filter(Brand::isActive)
                .map(brand -> new BrandOption(
                        brand.getId(),
                        brand.getName(),
                        brand.getLogoUrl()
                ))
                .toList();

        return ResponseEntity.ok(
                ApiResponse.success(brands, "Brands fetched successfully")
        );
    }

    public record BrandOption(Long id, String name, String logoUrl) {
    }
}
