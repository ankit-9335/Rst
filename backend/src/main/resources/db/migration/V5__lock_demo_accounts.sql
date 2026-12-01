-- V5__lock_demo_accounts.sql
-- F05: Disable seeded demo accounts in production migrations so known public credentials cannot be used.
UPDATE users
SET is_active = FALSE,
    password_hash = '!LOCKED_DEMO_ACCOUNT!'
WHERE email IN (
    'admin@dalchini.in',
    'owner@dalchini.in',
    'delivery@dalchini.in',
    'customer@dalchini.in',
    'staff@dalchini.in'
);
