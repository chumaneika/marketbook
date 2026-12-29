package org.magasbook.auth.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.auth.model.AuthAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthAccountRepository extends JpaRepository<AuthAccount, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthAccount> findForUpdateByPhoneNumber(String phoneNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthAccount> findForUpdateByResetHash(String resetHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthAccount> findForUpdateById(UUID accountId);

    @Modifying
    @Query(value = """
            INSERT INTO auth_accounts (id, phone_number, password_hash)
            VALUES (:id, :phoneNumber, :passwordHash)
            ON CONFLICT (phone_number) DO NOTHING
            """, nativeQuery = true)
    int insertAccount(@Param("id") UUID accountId, @Param("phoneNumber") String phoneNumber,
            @Param("passwordHash") String passwordHash);
}
