package org.magasbook.user.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    @Setter(AccessLevel.NONE)
    private UUID uuid;

    @Embedded
    private Fullname fullname;

    @Column(name = "nick_name", length = 25, unique = true)
    private String nickname;

    private Byte age;

    @Column(unique = true)
    private String email;

    @Column(name = "telegram_chat_id")
    private Long telegramChatId;

    @ElementCollection
    @CollectionTable(name = "user_preferences", joinColumns = @JoinColumn(name = "user_id"))
    @OrderColumn(name = "position")
    @Enumerated(EnumType.STRING)
    @Column(name = "preference", nullable = false, length = 25)
    private List<Preferences> preferences = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "user_markers", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "product_uuid", nullable = false)
    private Set<UUID> markedProductUuids = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "user_addresses", joinColumns = @JoinColumn(name = "user_id"))
    private Set<DeliveryAddress> addresses = new HashSet<>();

    public UserEntity(UUID accountUuid, Fullname fullname, byte age) {
        this.uuid = Objects.requireNonNull(accountUuid);
        this.fullname = Objects.requireNonNull(fullname);
        this.age = age;
    }
}
