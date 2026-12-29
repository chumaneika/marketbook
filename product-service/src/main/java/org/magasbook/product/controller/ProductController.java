package org.magasbook.product.controller;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.magasbook.product.dto.request.CreateCategoryRequest;
import org.magasbook.product.dto.request.CreateProductRequest;
import org.magasbook.product.dto.request.ProductFilterRequest;
import org.magasbook.product.dto.request.UpdateProductRequest;
import org.magasbook.product.dto.response.CategoryResponse;
import org.magasbook.product.dto.response.ProductResponse;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.service.ProductService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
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
    private static final Set<String> SORT_FIELDS = Set.of("title", "author", "price", "createdAt", "quantity");
    private final ProductService productService;

    @GetMapping
    public PagedModel<ProductResponse> getProducts(@Valid @ModelAttribute @ParameterObject ProductFilterRequest filter,
            @ParameterObject Pageable pageable) {
        for (var order : pageable.getSort()) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new InvalidRequestException("Unsupported product sort field");
            }
        }
        return new PagedModel<>(productService.getProducts(filter, pageable));
    }

    @GetMapping("/new")
    public PagedModel<ProductResponse> getNewProducts(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getNewProducts(PageRequest.of(page, size)));
    }

    @GetMapping("/popular")
    public PagedModel<ProductResponse> getPopularProducts(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getPopularProducts(PageRequest.of(page, size)));
    }

    @GetMapping("/{id}/similar")
    public PagedModel<ProductResponse> getSimilarProducts(@PathVariable("id") UUID productId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getSimilarProducts(productId, PageRequest.of(page, size)));
    }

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

    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return productService.getCategories();
    }

    @GetMapping("/categories/{id}")
    public CategoryResponse getCategory(@PathVariable("id") UUID categoryId) {
        return productService.getCategory(categoryId);
    }
}
