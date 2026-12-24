ALTER TABLE order_items ADD COLUMN available boolean NOT NULL DEFAULT true;

UPDATE order_items AS cart_item
SET available = false
FROM orders AS cart
WHERE cart.id = cart_item.order_id
    AND cart.status = 'WAITING'
    AND cart_item.quantity = 0;

CREATE INDEX order_items_product_order_idx ON order_items (product_uuid, order_id);
DROP INDEX order_items_available_product_idx;
