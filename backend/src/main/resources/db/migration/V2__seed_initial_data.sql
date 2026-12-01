-- V2__seed_initial_data.sql
-- Seed data for Dalchini restaurant platform (development & initial deployment)

-- BCrypt password hash for: Admin@123 (Work Factor 12)
-- $2a$12$K8M0U6R5T7W3X1Y9Z4Q2Lu8A7P6O5I4U3Y2T1R0E9W8Q7L6K5J4H3

-- 1. Users (Admin, Owner, Delivery Partner, Customer)
INSERT INTO users (id, email, phone, password_hash, first_name, last_name, role, is_active, is_email_verified) VALUES
(1, 'admin@dalchini.in', '+919876543210', '$2a$12$ljlSffy5F5Jj5lQ7a3m8CeB7Ue8N.e4L9iXkH8uP2wV1yM6oI5TzC', 'System', 'Admin', 'ADMIN', TRUE, TRUE),
(2, 'owner@dalchini.in', '+919876543211', '$2a$12$ljlSffy5F5Jj5lQ7a3m8CeB7Ue8N.e4L9iXkH8uP2wV1yM6oI5TzC', 'Rajesh', 'Sharma', 'OWNER', TRUE, TRUE),
(3, 'delivery@dalchini.in', '+919876543212', '$2a$12$ljlSffy5F5Jj5lQ7a3m8CeB7Ue8N.e4L9iXkH8uP2wV1yM6oI5TzC', 'Amit', 'Kumar', 'DELIVERY_PARTNER', TRUE, TRUE),
(4, 'customer@dalchini.in', '+919876543213', '$2a$12$ljlSffy5F5Jj5lQ7a3m8CeB7Ue8N.e4L9iXkH8uP2wV1yM6oI5TzC', 'Priya', 'Singh', 'CUSTOMER', TRUE, TRUE);

-- 2. Delivery Partner Profile
INSERT INTO delivery_partners (id, user_id, vehicle_type, vehicle_number, is_available, is_active) VALUES
(1, 3, 'Motorcycle', 'DL-01-AB-1234', TRUE, TRUE);

-- 3. Restaurant Profile
INSERT INTO restaurants (
    id, name, description, phone, email, address_line, city, state, postal_code,
    latitude, longitude, logo_public_id, banner_public_id, opening_hours,
    is_open, is_accepting_orders, delivery_fee, min_order_amount, tax_rate_percent,
    delivery_radius_km, average_preparation_time_minutes, owner_id
) VALUES (
    1,
    'Dalchini - Authentic Indian Cuisine',
    'Experience the richness of traditional Indian spices and royal heritage delicacies, crafted with love and fresh ingredients.',
    '+919876543211',
    'contact@dalchini.in',
    'Shop 12-14, Heritage Market, Connaught Place',
    'New Delhi',
    'Delhi',
    '110001',
    28.6315000,
    77.2167000,
    'dalchini/assets/logo',
    'dalchini/assets/banner',
    '{"monday": {"open": "11:00", "close": "23:00"}, "tuesday": {"open": "11:00", "close": "23:00"}, "wednesday": {"open": "11:00", "close": "23:00"}, "thursday": {"open": "11:00", "close": "23:00"}, "friday": {"open": "11:00", "close": "23:30"}, "saturday": {"open": "11:00", "close": "23:30"}, "sunday": {"open": "11:00", "close": "23:00"}}',
    TRUE,
    TRUE,
    40.00,
    199.00,
    5.00,
    12.00,
    30,
    2
);

-- 4. Categories
INSERT INTO categories (id, restaurant_id, name, description, image_public_id, sort_order, is_active) VALUES
(1, 1, 'Starters & Appetizers', 'Crispy, tangy, and flavorful appetisers to kickstart your feast.', 'dalchini/categories/starters', 1, TRUE),
(2, 1, 'Tandoori Kebabs', 'Charcoal-grilled delicacies marinated in traditional spiced yogurt.', 'dalchini/categories/tandoori', 2, TRUE),
(3, 1, 'Main Course (Curries)', 'Slow-cooked rich gravies simmered with aromatic spices.', 'dalchini/categories/main_course', 3, TRUE),
(4, 1, 'Biryani & Rice', 'Fragrant long-grain basmati rice layered with saffron and spices.', 'dalchini/categories/biryani', 4, TRUE),
(5, 1, 'Artisanal Breads', 'Clay oven-baked fresh Indian breads and naans.', 'dalchini/categories/breads', 5, TRUE),
(6, 1, 'Desserts & Beverages', 'Traditional Indian sweets and refreshing desi coolers.', 'dalchini/categories/desserts', 6, TRUE);

-- 5. Foods (MRP / Tax-Inclusive Pricing)
INSERT INTO foods (id, category_id, restaurant_id, name, description, base_price, discount_percent, image_public_id, is_vegetarian, is_available, preparation_time_minutes, sort_order, is_active) VALUES
-- Starters
(1, 1, 1, 'Crispy Corn & Waterchestnut', 'Tossed with bell peppers, green chilies, and aromatic herbs.', 249.00, 10.00, 'dalchini/foods/crispy_corn', TRUE, TRUE, 15, 1, TRUE),
(2, 1, 1, 'Dahi Ke Kebab', 'Hung yogurt patties delicately spiced, golden fried to a melt-in-mouth crisp.', 289.00, 0.00, 'dalchini/foods/dahi_kebab', TRUE, TRUE, 18, 2, TRUE),
(3, 1, 1, 'Amritsari Fish Tikka', 'Crispy river sole fillets marinated in carom seeds and gram flour batter.', 389.00, 0.00, 'dalchini/foods/amritsari_fish', FALSE, TRUE, 20, 3, TRUE),

-- Tandoori
(4, 2, 1, 'Paneer Tikka Shashlik', 'Cottage cheese cubes with charred capsicum and onion glazed in mustard oil marinade.', 329.00, 0.00, 'dalchini/foods/paneer_tikka', TRUE, TRUE, 20, 1, TRUE),
(5, 2, 1, 'Murgh Malai Tikka', 'Tender chicken morsels marinated in cashew paste, cream, and mild cardamom.', 399.00, 15.00, 'dalchini/foods/malai_tikka', FALSE, TRUE, 22, 2, TRUE),
(6, 2, 1, 'Tandoori Chicken', 'Classic spring chicken marinated overnight in Kashmiri chili and tandoori spices.', 349.00, 0.00, 'dalchini/foods/tandoori_chicken', FALSE, TRUE, 25, 3, TRUE),

-- Main Course
(7, 3, 1, 'Dal Makhani (Signature)', 'Black lentils slow-cooked for 24 hours with butter, cream, and plum tomatoes.', 299.00, 0.00, 'dalchini/foods/dal_makhani', TRUE, TRUE, 15, 1, TRUE),
(8, 3, 1, 'Paneer Butter Masala', 'Fresh cottage cheese cubes in a satin smooth creamy tomato and cashew nut gravy.', 349.00, 10.00, 'dalchini/foods/paneer_butter_masala', TRUE, TRUE, 18, 2, TRUE),
(9, 3, 1, 'Old Delhi Butter Chicken', 'Roasted tandoori chicken cooked in a rich, buttery tomato gravy with dried fenugreek.', 449.00, 0.00, 'dalchini/foods/butter_chicken', FALSE, TRUE, 20, 3, TRUE),
(10, 3, 1, 'Rogan Josh (Kashmiri Mutton)', 'Tender prime mutton shank stewed with Kashmiri chilies, fennel seeds, and ratanjot.', 549.00, 0.00, 'dalchini/foods/rogan_josh', FALSE, TRUE, 25, 4, TRUE),

-- Biryani
(11, 4, 1, 'Dum Murgh Biryani', 'Kolkata-style dum pukht chicken biryani with spiced potato and boiled egg.', 399.00, 0.00, 'dalchini/foods/chicken_biryani', FALSE, TRUE, 25, 1, TRUE),
(12, 4, 1, 'Awadhi Gosht Biryani', 'Fragrant basmati rice layered with marinated mutton pieces and caramelized onions.', 499.00, 0.00, 'dalchini/foods/mutton_biryani', FALSE, TRUE, 28, 2, TRUE),
(13, 4, 1, 'Subz Dum Biryani', 'Seasonal garden vegetables and paneer cubes cooked in a fragrant saffron rice pot.', 319.00, 0.00, 'dalchini/foods/veg_biryani', TRUE, TRUE, 20, 3, TRUE),

-- Breads
(14, 5, 1, 'Garlic Butter Naan', 'Refined flour leavened bread baked in tandoor and brushed with garlic butter.', 79.00, 0.00, 'dalchini/foods/garlic_naan', TRUE, TRUE, 10, 1, TRUE),
(15, 5, 1, 'Butter Roti (Whole Wheat)', 'Traditional whole wheat unleavened bread baked on charcoal and topped with butter.', 39.00, 0.00, 'dalchini/foods/butter_roti', TRUE, TRUE, 8, 2, TRUE),
(16, 5, 1, 'Amritsari Chur Chur Naan', 'Crispy layered naan stuffed with spiced potatoes and paneer, crushed with desi ghee.', 119.00, 0.00, 'dalchini/foods/chur_chur_naan', TRUE, TRUE, 12, 3, TRUE),

-- Desserts & Beverages
(17, 6, 1, 'Gulab Jamun with Rabri', 'Warm khoya dumplings soaked in saffron-rose syrup, served atop chilled rabri.', 159.00, 0.00, 'dalchini/foods/gulab_jamun', TRUE, TRUE, 10, 1, TRUE),
(18, 6, 1, 'Kesariya Phirni', 'Traditional ground rice pudding infused with saffron and cardamom, chilled in earthen clay pots.', 139.00, 0.00, 'dalchini/foods/phirni', TRUE, TRUE, 10, 2, TRUE),
(19, 6, 1, 'Punjabi Mango Lassi', 'Thick churned sweet yogurt blended with Alphonso mango pulp and pistachio flakes.', 129.00, 0.00, 'dalchini/foods/mango_lassi', TRUE, TRUE, 5, 3, TRUE);

-- 6. Food Variants
INSERT INTO food_variants (id, food_id, name, price, is_available, sort_order, is_active) VALUES
-- Tandoori Chicken variants
(1, 6, 'Half (4 pcs)', 349.00, TRUE, 1, TRUE),
(2, 6, 'Full (8 pcs)', 599.00, TRUE, 2, TRUE),
-- Butter Chicken variants
(3, 9, 'Half (Regular)', 449.00, TRUE, 1, TRUE),
(4, 9, 'Full (Family Pack)', 789.00, TRUE, 2, TRUE),
-- Dum Murgh Biryani variants
(5, 11, 'Regular (Serves 1)', 399.00, TRUE, 1, TRUE),
(6, 11, 'Large (Serves 2-3)', 699.00, TRUE, 2, TRUE);

-- 7. Food Add-ons
INSERT INTO food_addons (id, food_id, name, price, is_available, sort_order, is_active) VALUES
-- Biryani add-ons
(1, 11, 'Boondi Raita (200ml)', 49.00, TRUE, 1, TRUE),
(2, 11, 'Extra Salan Gravy', 39.00, TRUE, 2, TRUE),
(3, 11, 'Extra Boiled Egg', 25.00, TRUE, 3, TRUE),
-- Butter Chicken add-ons
(4, 9, 'Extra Cream & Butter Topping', 30.00, TRUE, 1, TRUE),
(5, 9, 'Green Chili Vinegar Onion Salad', 25.00, TRUE, 2, TRUE),
-- Dal Makhani add-ons
(6, 7, 'Extra White Butter (Makhan)', 30.00, TRUE, 1, TRUE);

-- 8. Customer Saved Address
INSERT INTO addresses (id, user_id, label, recipient_name, phone, address_line_1, address_line_2, area, city, state, postal_code, landmark, is_default) VALUES
(1, 4, 'Home', 'Priya Singh', '+919876543213', 'Flat 402, Lotus Towers', 'Barakhamba Road', 'Connaught Place', 'New Delhi', 'Delhi', '110001', 'Opposite Metro Gate 2', TRUE);

-- 9. Active Welcome Coupon
INSERT INTO coupons (id, restaurant_id, code, description, discount_type, discount_value, min_order_amount, max_discount_amount, total_usage_limit, per_user_limit, times_used, is_active, valid_from, valid_until) VALUES
(1, 1, 'WELCOME50', 'Get Flat ₹50 OFF on your first order above ₹299', 'FLAT', 50.00, 299.00, 50.00, 1000, 1, 0, TRUE, '2026-01-01 00:00:00', '2027-12-31 23:59:59'),
(2, 1, 'DALCHINI20', 'Get 20% OFF up to ₹100 on orders above ₹499', 'PERCENTAGE', 20.00, 499.00, 100.00, 500, 2, 0, TRUE, '2026-01-01 00:00:00', '2027-12-31 23:59:59');
