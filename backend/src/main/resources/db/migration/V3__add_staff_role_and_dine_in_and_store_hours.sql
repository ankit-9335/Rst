-- V3__add_staff_role_and_dine_in_and_store_hours.sql
-- 1. Extend users.role to support restaurant counter/waiter STAFF
ALTER TABLE users
    MODIFY COLUMN role ENUM('CUSTOMER', 'OWNER', 'DELIVERY_PARTNER', 'ADMIN', 'STAFF') NOT NULL DEFAULT 'CUSTOMER';

-- 2. Extend orders.order_type to support DINE_IN orders taken at restaurant
ALTER TABLE orders
    MODIFY COLUMN order_type ENUM('DELIVERY', 'PICKUP', 'DINE_IN') NOT NULL DEFAULT 'DELIVERY';

-- 3. Update Dalchini restaurant details from Google listing & set 9 AM - 11 PM operating hours
UPDATE restaurants
SET name = 'Dalchini - The Taste of India',
    phone = '+91 94545 63856',
    address_line = 'Ada Colony, Pathak Market, Naini',
    city = 'Prayagraj',
    state = 'Uttar Pradesh',
    postal_code = '211008',
    opening_hours = '{"opening": "09:00", "closing": "23:00"}'
WHERE id = 1;

-- 4. Seed a demo Restaurant Staff account (password matches seeded demo accounts)
INSERT INTO users (email, phone, password_hash, first_name, last_name, role, is_active, is_email_verified)
SELECT 'staff@dalchini.in', '+919876543214', '$2a$12$ljlSffy5F5Jj5lQ7a3m8CeB7Ue8N.e4L9iXkH8uP2wV1yM6oI5TzC', 'Vikram', 'Verma', 'STAFF', TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'staff@dalchini.in');
