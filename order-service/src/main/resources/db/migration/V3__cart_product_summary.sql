ALTER TABLE order_items
    ADD COLUMN product_author varchar(25),
    ADD COLUMN product_photo varchar(255),
    ADD COLUMN product_weight double precision;
