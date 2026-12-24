CREATE TABLE completed_order_products (
    order_uuid uuid NOT NULL,
    buyer_uuid uuid NOT NULL,
    product_uuid uuid NOT NULL,
    PRIMARY KEY (order_uuid, product_uuid)
);
