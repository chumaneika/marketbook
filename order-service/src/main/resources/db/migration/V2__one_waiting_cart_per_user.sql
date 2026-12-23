CREATE UNIQUE INDEX orders_one_waiting_cart_per_user_idx ON orders (user_uuid) WHERE status = 'WAITING';
