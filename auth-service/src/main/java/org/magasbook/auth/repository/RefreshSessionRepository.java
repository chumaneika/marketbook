package org.magasbook.auth.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.auth.model.RefreshSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshSession> findByTokenHash(String tokenHash);

    @Query("""
            select count(s) > 0 from RefreshSession s
            where s.id = :sessionId and s.account.id = :accountId and s.expiresAt > :now
              and s.account.blocked = false and s.account.role = :role
            """)
    boolean isActive(UUID sessionId, UUID accountId, String role, Instant now);

    List<RefreshSession> findByAccountIdAndExpiresAtAfterOrderByExpiresAtDesc(UUID accountId, Instant now);

    @Modifying
    @Query("delete from RefreshSession s where s.account.id = :accountId and s.id = :sessionId")
    void revoke(UUID accountId, UUID sessionId);

    @Modifying
    @Query("delete from RefreshSession s where s.account.id = :accountId")
    void revokeAll(UUID accountId);
}
