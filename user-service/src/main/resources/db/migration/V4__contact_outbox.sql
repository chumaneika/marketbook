CREATE TABLE contact_outbox (
    version BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_uuid UUID NOT NULL,
    email VARCHAR(255),
    telegram_chat_id BIGINT
);

CREATE FUNCTION enqueue_contacts() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' AND NEW.email IS NULL AND NEW.telegram_chat_id IS NULL THEN
        RETURN NEW;
    END IF;
    IF TG_OP = 'UPDATE' AND NEW.email IS NOT DISTINCT FROM OLD.email
            AND NEW.telegram_chat_id IS NOT DISTINCT FROM OLD.telegram_chat_id THEN
        RETURN NEW;
    END IF;
    INSERT INTO contact_outbox (user_uuid, email, telegram_chat_id)
    VALUES (NEW.uuid, NEW.email, NEW.telegram_chat_id);
    RETURN NEW;
END;
$$;

CREATE TRIGGER users_contacts_changed
AFTER INSERT OR UPDATE OF email, telegram_chat_id ON users
FOR EACH ROW EXECUTE FUNCTION enqueue_contacts();

INSERT INTO contact_outbox (user_uuid, email, telegram_chat_id)
SELECT uuid, email, telegram_chat_id FROM users
WHERE email IS NOT NULL OR telegram_chat_id IS NOT NULL;
