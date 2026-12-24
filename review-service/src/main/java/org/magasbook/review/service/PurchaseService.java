package org.magasbook.review.service;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.dto.kafka.OrderCompletedEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public void recordOrder(OrderCompletedEvent event) {
        var purchaseRows = event.productIds().stream()
                .map(productId -> new Object[] {event.orderId(), event.userId(), productId})
                .toList();
        jdbcTemplate.batchUpdate("""
                INSERT INTO completed_order_products (order_uuid, buyer_uuid, product_uuid)
                VALUES (?, ?, ?)
                ON CONFLICT (order_uuid, product_uuid) DO NOTHING
                """, purchaseRows);
    }
}
