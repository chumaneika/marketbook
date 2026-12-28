package org.magasbook.user.repository;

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
public class ContactOutboxRepository {
    private final JdbcTemplate jdbcTemplate;

    public Optional<ContactSnapshot> lockNext() {
        // Compaction retains the last record per key, so do not overtake an older locked snapshot.
        return jdbcTemplate.query("""
                SELECT user_uuid, version, email, telegram_chat_id FROM contact_outbox
                ORDER BY version LIMIT 1 FOR UPDATE
                """, (row, index) -> new ContactSnapshot(row.getObject("user_uuid", UUID.class),
                row.getLong("version"), row.getString("email"), row.getObject("telegram_chat_id", Long.class)))
                .stream().findFirst();
    }

    public void delete(long version) {
        jdbcTemplate.update("DELETE FROM contact_outbox WHERE version = ?", version);
    }

    public record ContactSnapshot(UUID userUuid, long version, String email, Long telegramChatId) {}
}
