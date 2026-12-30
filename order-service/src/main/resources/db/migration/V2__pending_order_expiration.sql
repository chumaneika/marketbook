CREATE INDEX orders_pending_expiration_idx ON orders (placed_at, id) WHERE status = 'PENDING';
