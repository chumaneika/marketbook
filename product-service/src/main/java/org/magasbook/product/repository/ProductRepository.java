package org.magasbook.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.product.model.CategoryEntity;
import org.magasbook.product.model.ProductEntity;
import org.magasbook.product.model.StatusProduct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {
    Optional<ProductEntity> findByUuid(UUID uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductEntity> findForUpdateByUuid(UUID productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductEntity p where p.uuid in :productIds order by p.id")
    List<ProductEntity> findAllForUpdate(Collection<UUID> productIds);

    @EntityGraph(attributePaths = "category")
    @Query("""
            select p from ProductEntity p left join p.category c
            where p.status = org.magasbook.product.model.StatusProduct.ACTIVE
              and (locate(lower(:query), lower(p.title)) > 0 or locate(lower(:query), lower(p.author)) > 0)
              and (:categoryId is null or c.uuid = :categoryId)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
              and (:inStock is null or (:inStock = true and p.quantity > 0)
                                    or (:inStock = false and p.quantity = 0))
            """)
    Page<ProductEntity> search(String query, UUID categoryId, Integer minPrice, Integer maxPrice,
            Boolean inStock, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<ProductEntity> findByStatusOrderByCreatedAtDescIdDesc(StatusProduct status, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("""
            select p from ProductEntity p
            where p.status = org.magasbook.product.model.StatusProduct.ACTIVE
              and p.uuid <> :productId and (p.category = :category or p.author = :author)
            order by p.createdAt desc, p.id desc
            """)
    Page<ProductEntity> findSimilar(UUID productId, CategoryEntity category, String author, Pageable pageable);

    @Query(value = """
            select p.* from products p
            join reserved_products item on item.product_uuid = p.uuid
            join product_reservations r on r.id = item.reservation_id
            where p.status = 'ACTIVE' and r.status = 'CONFIRMED'
            group by p.id
            order by sum(item.quantity) desc, p.id
            """, countQuery = """
            select count(distinct p.id) from products p
            join reserved_products item on item.product_uuid = p.uuid
            join product_reservations r on r.id = item.reservation_id
            where p.status = 'ACTIVE' and r.status = 'CONFIRMED'
            """, nativeQuery = true)
    Page<ProductEntity> findPopular(Pageable pageable);

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);
}
