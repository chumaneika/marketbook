package org.magasbook.auth.model;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "auth_accounts")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class AuthAccount {
    @Id
    private UUID id;

    @Generated
    @Column(name = "internal_id", nullable = false, unique = true, insertable = false, updatable = false)
    private Long internalId;

    @Column(name = "phone_number", nullable = false, length = 16)
    private String phoneNumber;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role;

    public void toggleAdminRole() {
        role = switch (role) {
            case "AUTHENTICATED" -> "ADMIN";
            case "ADMIN" -> "AUTHENTICATED";
            default -> throw new IllegalStateException("Only regular accounts and administrators can change roles here");
        };
    }
}
