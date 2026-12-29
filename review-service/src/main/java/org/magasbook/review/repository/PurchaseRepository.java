package org.magasbook.review.repository;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PurchaseRepository {
    private final JdbcTemplate jdbcTemplate;

    public boolean hasPurchasedProduct(UUID buyerId, UUID productId) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM completed_order_products WHERE buyer_uuid = ? AND product_uuid = ?
                )
                """, Boolean.class, buyerId, productId));
    }

    public void insertPurchasedProducts(UUID orderId, UUID buyerId, List<UUID> productIds) {
        var purchaseRows = productIds.stream()
                .map(productId -> new Object[] {orderId, buyerId, productId})
                .toList();
        jdbcTemplate.batchUpdate("""
                INSERT INTO completed_order_products (order_uuid, buyer_uuid, product_uuid)
                VALUES (?, ?, ?)
                ON CONFLICT (order_uuid, product_uuid) DO NOTHING
                """, purchaseRows);
    }
}
