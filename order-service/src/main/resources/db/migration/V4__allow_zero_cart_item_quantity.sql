ALTER TABLE order_items
    DROP CONSTRAINT order_items_quantity_check,
    ADD CONSTRAINT order_items_quantity_check CHECK (quantity >= 0);

CREATE INDEX order_items_available_product_idx ON order_items (product_uuid, order_id) WHERE quantity > 0;
