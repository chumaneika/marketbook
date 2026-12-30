package org.magasbook.product.controller;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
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

    @Operation(tags = "Каталог", summary = "Найти книги",
            description = "Поиск по названию или автору. Сортировка по title, author, price, createdAt или quantity."
                    + " Например, sort=price,asc. Первая страница имеет номер 0.")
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

    @Operation(tags = "Каталог", summary = "Показать новинки")
    @GetMapping("/new")
    public PagedModel<ProductResponse> getNewProducts(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getNewProducts(PageRequest.of(page, size)));
    }

    @Operation(tags = "Каталог", summary = "Показать популярные книги",
            description = "Рейтинг основан на количестве книг в подтверждённых резервах.")
    @GetMapping("/popular")
    public PagedModel<ProductResponse> getPopularProducts(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getPopularProducts(PageRequest.of(page, size)));
    }

    @Operation(tags = "Каталог", summary = "Найти книги того же автора или категории")
    @GetMapping("/{id}/similar")
    public PagedModel<ProductResponse> getSimilarProducts(@PathVariable("id") UUID productId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(productService.getSimilarProducts(productId, PageRequest.of(page, size)));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @Operation(tags = "Управление каталогом", summary = "Добавить книгу",
            description = "Только ADMIN и SENIOR_ADMIN.")
    @PostMapping("/create")
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @Operation(tags = "Каталог", summary = "Получить карточку книги")
    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable("id") UUID productId) {
        return productService.getProduct(productId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @Operation(tags = "Управление каталогом", summary = "Обновить книгу",
            description = "Только ADMIN и SENIOR_ADMIN. Для изменения остатка передайте новое quantity"
                    + " и прежнее expectedQuantity. При конфликте остатка вернётся 409."
                    + " Для правки карточки без изменения остатка опустите оба поля.")
    @PutMapping("/update-product")
    public void updateProduct(@Valid @RequestBody UpdateProductRequest request) {
        productService.updateProduct(request);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @Operation(tags = "Управление каталогом", summary = "Изменить статус книги",
            description = "Только ADMIN и SENIOR_ADMIN. Передайте UUID книги в id и новый статус в status.")
    @DeleteMapping("/delete-product")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@RequestParam("id") UUID productId, @RequestParam StatusProduct status) {
        productService.changeStatus(productId, status);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SENIOR_ADMIN')")
    @Operation(tags = "Категории", summary = "Добавить категорию",
            description = "Только ADMIN и SENIOR_ADMIN. Для вложенной категории укажите parentId.")
    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return productService.createCategory(request);
    }

    @Operation(tags = "Категории", summary = "Получить список категорий")
    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return productService.getCategories();
    }

    @Operation(tags = "Категории", summary = "Получить категорию по UUID")
    @GetMapping("/categories/{id}")
    public CategoryResponse getCategory(@PathVariable("id") UUID categoryId) {
        return productService.getCategory(categoryId);
    }
}
