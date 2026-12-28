package org.magasbook.product.repository;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class StockOutboxRepository {
    private final JdbcTemplate jdbcTemplate;

    public Optional<StockChange> lockNext() {
        return jdbcTemplate.query("""
                SELECT id, product_uuid, quantity FROM stock_outbox
                ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new StockChange(row.getLong("id"),
                row.getObject("product_uuid", UUID.class), row.getInt("quantity")))
                .stream().findFirst();
    }

    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM stock_outbox WHERE id = ?", id);
    }

    public record StockChange(long version, UUID productId, int quantity) {}
}
