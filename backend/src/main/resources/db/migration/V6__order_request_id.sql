ALTER TABLE orders ADD COLUMN request_id UUID;
ALTER TABLE orders ADD CONSTRAINT uk_orders_consumer_request UNIQUE (consumer_id, request_id);
