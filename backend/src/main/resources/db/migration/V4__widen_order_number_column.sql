-- V4__widen_order_number_column.sql
-- F01: Widen orders.order_number from VARCHAR(20) to VARCHAR(40) so generated order numbers (22+ chars) fit safely in MySQL strict mode.
ALTER TABLE orders
    MODIFY COLUMN order_number VARCHAR(40) NOT NULL;
