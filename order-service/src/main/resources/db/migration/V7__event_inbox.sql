CREATE TABLE processed_events (
    topic TEXT NOT NULL,
    event_id TEXT NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (topic, event_id)
);

CREATE TABLE product_stock_versions (
    product_uuid UUID PRIMARY KEY,
    version BIGINT NOT NULL,
    available BOOLEAN NOT NULL
);
