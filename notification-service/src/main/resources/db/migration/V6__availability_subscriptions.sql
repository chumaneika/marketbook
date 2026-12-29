CREATE TABLE availability_subscriptions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    uuid uuid NOT NULL UNIQUE,
    user_uuid uuid NOT NULL,
    product_uuid uuid NOT NULL,
    subscribed_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_uuid, product_uuid)
);

CREATE INDEX subscriptions_product_time_idx ON availability_subscriptions (product_uuid, subscribed_at);
