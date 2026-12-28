CREATE TABLE stock_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_uuid UUID NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity >= 0)
);

-- A transition is durable even when inventory is changed outside the HTTP API.
CREATE FUNCTION enqueue_stock_change() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' AND NEW.quantity > 0 THEN
        RETURN NEW;
    END IF;
    IF TG_OP = 'UPDATE' AND (OLD.quantity = 0) = (NEW.quantity = 0) THEN
        RETURN NEW;
    END IF;
    INSERT INTO stock_outbox (product_uuid, quantity) VALUES (NEW.uuid, NEW.quantity);
    RETURN NEW;
END;
$$;

CREATE TRIGGER products_stock_changed
AFTER INSERT OR UPDATE OF quantity ON products
FOR EACH ROW EXECUTE FUNCTION enqueue_stock_change();

INSERT INTO stock_outbox (product_uuid, quantity)
SELECT uuid, quantity FROM products WHERE quantity = 0;
