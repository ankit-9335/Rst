-- V6__fix_prayagraj_coordinates_and_manual_closed.sql
-- F15: Align restaurant coordinates with Naini, Prayagraj address.
-- F24: Track manual store closure separately from scheduled 9AM-11PM hours.
ALTER TABLE restaurants
    ADD COLUMN manual_closed BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE restaurants
SET latitude = 25.3910000,
    longitude = 81.8690000
WHERE id = 1;
