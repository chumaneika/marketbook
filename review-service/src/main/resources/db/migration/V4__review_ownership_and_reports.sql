CREATE INDEX completed_order_products_buyer_product_idx
    ON completed_order_products (buyer_uuid, product_uuid);

-- Keep earlier duplicates for existing databases, but display only the most recent review.
ALTER TABLE reviews ADD COLUMN archived boolean NOT NULL DEFAULT false;

UPDATE reviews older SET archived = true
WHERE EXISTS (
    SELECT 1 FROM reviews newer
    WHERE newer.user_uuid = older.user_uuid AND newer.product_uuid = older.product_uuid
      AND newer.id > older.id
);

CREATE UNIQUE INDEX reviews_author_product_key ON reviews (user_uuid, product_uuid) WHERE NOT archived;

CREATE TABLE review_reports (
    review_id bigint NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    reporter_uuid uuid NOT NULL,
    reason varchar(500) NOT NULL,
    reported_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (review_id, reporter_uuid)
);
