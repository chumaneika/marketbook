package org.magasbook.product.controller;

import java.util.UUID;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @PostMapping("/create")
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable("id") UUID productId) {
        return productService.getProduct(productId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @PutMapping("/update-product")
    public void updateProduct(@Valid @RequestBody UpdateProductRequest request) {
        productService.updateProduct(request);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @DeleteMapping("/delete-product")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@RequestParam("id") UUID productId, @RequestParam StatusProduct status) {
        productService.changeStatus(productId, status);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return productService.createCategory(request);
    }

    @GetMapping("/categories/{id}")
    public CategoryResponse getCategory(@PathVariable("id") UUID categoryId) {
        return productService.getCategory(categoryId);
    }
}
