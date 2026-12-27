package org.magasbook.notification.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "notification_recipients")
@Getter
public class NotificationRecipientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_uuid", nullable = false, unique = true, updatable = false)
    private UUID userUuid;

    @Column(name = "contacts_version", nullable = false)
    private long contactsVersion;

    @ElementCollection
    @CollectionTable(name = "notification_contacts", joinColumns = @JoinColumn(name = "recipient_id"))
    private Set<NotificationContact> contacts = new HashSet<>();

    public void replaceContacts(long version, Set<NotificationContact> snapshot) {
        contacts.clear();
        contacts.addAll(snapshot);
        contactsVersion = version;
    }
}
