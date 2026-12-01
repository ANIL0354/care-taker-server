ALTER TABLE bookings
    ADD COLUMN patient_latitude DOUBLE PRECISION,
    ADD COLUMN patient_longitude DOUBLE PRECISION,
    ADD COLUMN total_fare NUMERIC(10, 2) NOT NULL DEFAULT 800.00;

ALTER TABLE bookings
    ADD CONSTRAINT chk_bookings_patient_latitude
        CHECK (patient_latitude IS NULL OR (patient_latitude >= -90 AND patient_latitude <= 90)),
    ADD CONSTRAINT chk_bookings_patient_longitude
        CHECK (patient_longitude IS NULL OR (patient_longitude >= -180 AND patient_longitude <= 180)),
    ADD CONSTRAINT chk_bookings_total_fare CHECK (total_fare >= 0);

UPDATE bookings
SET total_fare = 800.00 * (SELECT COUNT(*) FROM rides WHERE rides.booking_id = bookings.id);
