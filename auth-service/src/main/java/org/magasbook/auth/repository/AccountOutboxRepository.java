package org.magasbook.auth.repository;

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
public class AccountOutboxRepository {
    private final JdbcTemplate jdbcTemplate;

    public void enqueue(UUID accountId) {
        jdbcTemplate.update("INSERT INTO account_outbox (account_uuid) VALUES (?)", accountId);
    }

    public Optional<Registration> lockNext() {
        return jdbcTemplate.query("""
                SELECT id, account_uuid FROM account_outbox
                ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new Registration(row.getLong("id"), row.getObject("account_uuid", UUID.class)))
                .stream().findFirst();
    }

    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM account_outbox WHERE id = ?", id);
    }

    public record Registration(long id, UUID accountId) {}
}
