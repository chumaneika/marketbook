CREATE TABLE user_addresses (
    uuid uuid PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    city varchar(100) NOT NULL,
    street varchar(150) NOT NULL,
    house varchar(30) NOT NULL,
    apartment varchar(20),
    postal_code varchar(20)
);

CREATE INDEX user_addresses_user_id_idx ON user_addresses(user_id);

-- An empty snapshot removes the recipient's contacts in notification-service.
CREATE FUNCTION enqueue_deleted_contacts() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO contact_outbox (user_uuid) VALUES (OLD.uuid);
    RETURN OLD;
END;
$$;

CREATE TRIGGER users_contacts_deleted
AFTER DELETE ON users
FOR EACH ROW EXECUTE FUNCTION enqueue_deleted_contacts();
