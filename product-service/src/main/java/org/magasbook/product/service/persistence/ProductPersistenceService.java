package org.magasbook.product.service.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.magasbook.product.dto.request.ProductFilterRequest;
import org.magasbook.product.exception.InvalidRequestException;
import org.magasbook.product.exception.ResourceNotFoundException;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.ProductReservationEntity;
import org.magasbook.product.model.StatusProduct;
import org.magasbook.product.repository.CategoryRepository;
import org.magasbook.product.repository.ProductRepository;
import org.magasbook.product.repository.ProductReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ProductPersistenceService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductReservationRepository productReservationRepository;

    public Page<ProductEntity> getProducts(ProductFilterRequest filter, Pageable pageable) {
        String query = filter.query() == null ? "" : filter.query().strip();
        if (pageable.isPaged()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    pageable.getSort().and(Sort.by("id")));
        }
        return productRepository.search(query, filter.categoryId(), filter.minPrice(), filter.maxPrice(),
                filter.inStock(), pageable);
    }

    public List<CategoryEntity> getCategories() {
        return categoryRepository.findAllByOrderByTitleAscIdAsc();
    }

    public Page<ProductEntity> getNewProducts(Pageable pageable) {
        return productRepository.findByStatusOrderByCreatedAtDescIdDesc(StatusProduct.ACTIVE, pageable);
    }

    public Page<ProductEntity> getSimilarProducts(ProductEntity product, Pageable pageable) {
        return productRepository.findSimilar(product.getUuid(), product.getCategory(), product.getAuthor(), pageable);
    }

    public Page<ProductEntity> getPopularProducts(Pageable pageable) {
        return productRepository.findPopular(pageable);
    }

    public List<ProductEntity> getProductsForUpdate(Collection<UUID> productIds) {
        List<ProductEntity> products = productRepository.findAllForUpdate(productIds);
        if (products.size() != productIds.size()) {
            throw new ResourceNotFoundException("Product not found");
        }
        return products;
    }

    public ProductReservationEntity getOrCreateReservationForUpdate(UUID orderId) {
        productReservationRepository.insertIfAbsent(orderId);
        return getReservationForUpdate(orderId);
    }

    public ProductReservationEntity getReservationForUpdate(UUID orderId) {
        return productReservationRepository.findForUpdateByOrderUuid(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }

    public void requireUniqueTitle(String title) {
        if (productRepository.existsByTitle(title)) {
            throw duplicateTitle();
        }
    }

    public void requireUniqueTitle(String title, Long productId) {
        if (productRepository.existsByTitleAndIdNot(title, productId)) {
            throw duplicateTitle();
        }
    }

    public ProductEntity getProductForUpdate(UUID productId) {
        return productRepository.findForUpdateByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    public CategoryEntity saveCategory(CategoryEntity category) {
        return categoryRepository.save(category);
    }

    public ProductEntity getProduct(UUID productId) {
        return productRepository.findByUuid(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    public CategoryEntity getCategory(UUID categoryId) {
        return categoryRepository.findByUuid(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    public ProductEntity saveProduct(ProductEntity product) {
        try {
            return productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && "products_title_key".equals(violation.getConstraintName())) {
                throw duplicateTitle();
            }
            throw exception;
        }
    }

    private static InvalidRequestException duplicateTitle() {
        return new InvalidRequestException("A product with this title already exists");
    }
}
