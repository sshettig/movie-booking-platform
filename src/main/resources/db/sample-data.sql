-- Sample data for testing

-- Insert Sample Users
INSERT INTO users (id, email, password_hash, first_name, last_name, phone, role, is_active) VALUES
    ('123e4567-e89b-12d3-a456-426614174000', 'customer@example.com', '$2a$10$dummyHashForDemo', 'John', 'Doe', '9876543210', 'CUSTOMER', true),
    ('223e4567-e89b-12d3-a456-426614174000', 'partner@example.com', '$2a$10$dummyHashForDemo', 'Theatre', 'Owner', '9876543211', 'THEATRE_PARTNER', true);

-- Insert Sample Theatres
INSERT INTO theatres (id, name, partner_id, address, city, state, pincode, latitude, longitude, contact_phone, is_active) VALUES
    ('323e4567-e89b-12d3-a456-426614174000', 'PVR Cinemas', '223e4567-e89b-12d3-a456-426614174000', '123 Mall Road', 'Mumbai', 'Maharashtra', '400001', 19.0760, 72.8777, '022-12345678', true),
    ('423e4567-e89b-12d3-a456-426614174000', 'INOX Theatre', '223e4567-e89b-12d3-a456-426614174000', '456 Park Street', 'Mumbai', 'Maharashtra', '400002', 19.0760, 72.8777, '022-87654321', true);

-- Insert Sample Screens
INSERT INTO screens (id, theatre_id, name, total_seats) VALUES
    ('523e4567-e89b-12d3-a456-426614174000', '323e4567-e89b-12d3-a456-426614174000', 'Screen 1', 100),
    ('623e4567-e89b-12d3-a456-426614174000', '323e4567-e89b-12d3-a456-426614174000', 'Screen 2', 100),
    ('723e4567-e89b-12d3-a456-426614174000', '423e4567-e89b-12d3-a456-426614174000', 'Screen 1', 100);

-- Insert Sample Movies
INSERT INTO movies (id, title, description, duration_minutes, language, genre, release_date, rating, is_active) VALUES
    ('823e4567-e89b-12d3-a456-426614174000', 'The Great Adventure', 'An epic adventure movie', 150, 'Hindi', 'Action', '2024-01-15', 'UA', true),
    ('923e4567-e89b-12d3-a456-426614174000', 'Comedy Nights', 'A hilarious comedy', 120, 'Hindi', 'Comedy', '2024-01-20', 'U', true),
    ('a23e4567-e89b-12d3-a456-426614174000', 'The Thriller', 'A suspenseful thriller', 140, 'English', 'Thriller', '2024-02-01', 'A', true);
