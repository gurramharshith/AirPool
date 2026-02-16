-- V2__sample_data.sql
-- Sample data for testing

-- Insert sample rides
INSERT INTO rides (cab_capacity, total_luggage_capacity, status, created_at)
VALUES 
    (4, 8, 'WAITING', CURRENT_TIMESTAMP),
    (4, 8, 'WAITING', CURRENT_TIMESTAMP),
    (4, 8, 'IN_PROGRESS', CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
    (4, 8, 'COMPLETED', CURRENT_TIMESTAMP - INTERVAL '2 hours');

-- Insert sample passengers
INSERT INTO passengers (phone_number, name, luggage_count, detour_tolerance_minutes, 
                       pickup_latitude, pickup_longitude, dropoff_latitude, dropoff_longitude,
                       status, ride_id, created_at)
VALUES 
    ('14155552671', 'John Smith', 1, 15, 37.7749, -122.4194, 37.7849, -122.4294, 'CONFIRMED', 1, CURRENT_TIMESTAMP),
    ('14155552672', 'Jane Doe', 2, 20, 37.7749, -122.4194, 37.7849, -122.4294, 'CONFIRMED', 1, CURRENT_TIMESTAMP),
    ('14155552673', 'Bob Johnson', 1, 10, 37.7749, -122.4194, 37.7949, -122.4394, 'WAITING', NULL, CURRENT_TIMESTAMP),
    ('14155552674', 'Alice Brown', 0, 25, 37.7649, -122.4094, 37.7749, -122.4194, 'CONFIRMED', 2, CURRENT_TIMESTAMP),
    ('14155552675', 'Charlie Wilson', 2, 12, 37.7749, -122.4194, 37.8049, -122.4494, 'PICKED_UP', 3, CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
    ('14155552676', 'Diana Prince', 1, 18, 37.7649, -122.4094, 37.8049, -122.4494, 'PICKED_UP', 3, CURRENT_TIMESTAMP - INTERVAL '20 minutes');

-- Insert sample fares
INSERT INTO fares (passenger_id, ride_id, base_fare, distance_charge_km, duration_charge_minute, 
                   surge_price_multiplier, pooling_discount, total_fare, created_at)
VALUES 
    (1, 1, 3.0, 2.25, 5.0, 1.0, 2.0, 8.25, CURRENT_TIMESTAMP),
    (2, 1, 3.0, 2.25, 5.0, 1.0, 2.0, 8.25, CURRENT_TIMESTAMP),
    (4, 2, 3.0, 1.5, 4.0, 1.0, 2.0, 6.5, CURRENT_TIMESTAMP),
    (5, 3, 3.0, 3.0, 6.0, 1.2, 5.0, 5.2, CURRENT_TIMESTAMP - INTERVAL '30 minutes'),
    (6, 3, 3.0, 3.0, 6.0, 1.2, 5.0, 5.2, CURRENT_TIMESTAMP - INTERVAL '20 minutes');

-- Insert sample cancellations
INSERT INTO cancellations (passenger_id, ride_id, type, reason, cancelled_at)
VALUES 
    (3, NULL, 'USER_REQUEST', 'Changed plans', CURRENT_TIMESTAMP - INTERVAL '1 hour');
