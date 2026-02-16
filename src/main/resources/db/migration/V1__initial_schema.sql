-- V1__initial_schema.sql
-- Initial database schema for AirPool system

-- Create passengers table
CREATE TABLE IF NOT EXISTS passengers (
    id BIGSERIAL PRIMARY KEY,
    phone_number VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    luggage_count INTEGER NOT NULL CHECK (luggage_count >= 0 AND luggage_count <= 3),
    detour_tolerance_minutes INTEGER NOT NULL CHECK (detour_tolerance_minutes > 0),
    pickup_latitude DOUBLE PRECISION NOT NULL,
    pickup_longitude DOUBLE PRECISION NOT NULL,
    dropoff_latitude DOUBLE PRECISION NOT NULL,
    dropoff_longitude DOUBLE PRECISION NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    ride_id BIGINT,
    base_fare DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP
);

-- Create index on phone number for quick lookup
CREATE INDEX idx_passenger_phone_number ON passengers(phone_number);
CREATE INDEX idx_passenger_status ON passengers(status);
CREATE INDEX idx_passenger_created_at ON passengers(created_at);
CREATE INDEX idx_passenger_ride_id ON passengers(ride_id);

-- Create rides table
CREATE TABLE IF NOT EXISTS rides (
    id BIGSERIAL PRIMARY KEY,
    cab_capacity INTEGER NOT NULL DEFAULT 4,
    total_luggage_capacity INTEGER NOT NULL DEFAULT 8,
    current_luggage_count INTEGER DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    current_latitude DOUBLE PRECISION,
    current_longitude DOUBLE PRECISION,
    total_route_cost_km DOUBLE PRECISION,
    total_fare DOUBLE PRECISION,
    estimated_duration_minutes INTEGER,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    cancelled_at TIMESTAMP
);

-- Create index on ride status
CREATE INDEX idx_ride_status ON rides(status);
CREATE INDEX idx_ride_created_at ON rides(created_at);

-- Add foreign key from passengers to rides
ALTER TABLE passengers 
ADD CONSTRAINT fk_passenger_ride 
FOREIGN KEY (ride_id) REFERENCES rides(id) ON DELETE SET NULL;

-- Create fares table
CREATE TABLE IF NOT EXISTS fares (
    id BIGSERIAL PRIMARY KEY,
    passenger_id BIGINT NOT NULL,
    ride_id BIGINT NOT NULL,
    base_fare DOUBLE PRECISION NOT NULL,
    distance_charge_km DOUBLE PRECISION NOT NULL,
    duration_charge_minute DOUBLE PRECISION NOT NULL,
    surge_price_multiplier DOUBLE PRECISION DEFAULT 1.0,
    pooling_discount DOUBLE PRECISION DEFAULT 0.0,
    total_fare DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fare_passenger FOREIGN KEY (passenger_id) REFERENCES passengers(id) ON DELETE CASCADE,
    CONSTRAINT fk_fare_ride FOREIGN KEY (ride_id) REFERENCES rides(id) ON DELETE CASCADE
);

-- Create indexes on fares table
CREATE INDEX idx_fare_passenger_id ON fares(passenger_id);
CREATE INDEX idx_fare_ride_id ON fares(ride_id);
CREATE INDEX idx_fare_created_at ON fares(created_at);

-- Create cancellations table
CREATE TABLE IF NOT EXISTS cancellations (
    id BIGSERIAL PRIMARY KEY,
    passenger_id BIGINT,
    ride_id BIGINT,
    type VARCHAR(30) NOT NULL,
    reason TEXT,
    refund_amount DOUBLE PRECISION DEFAULT 0.0,
    cancelled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cancellation_passenger FOREIGN KEY (passenger_id) REFERENCES passengers(id) ON DELETE SET NULL,
    CONSTRAINT fk_cancellation_ride FOREIGN KEY (ride_id) REFERENCES rides(id) ON DELETE CASCADE
);

-- Create indexes on cancellations table
CREATE INDEX idx_cancellation_passenger_id ON cancellations(passenger_id);
CREATE INDEX idx_cancellation_ride_id ON cancellations(ride_id);
CREATE INDEX idx_cancellation_created_at ON cancellations(cancelled_at);

-- Create view for ride statistics
CREATE OR REPLACE VIEW ride_statistics AS
SELECT
    r.id,
    r.status,
    COUNT(p.id) as passenger_count,
    SUM(p.luggage_count) as total_luggage,
    SUM(f.total_fare) as total_fare,
    AVG(f.total_fare) as avg_fare
FROM rides r
LEFT JOIN passengers p ON r.id = p.ride_id
LEFT JOIN fares f ON r.id = f.ride_id
GROUP BY r.id, r.status;

-- Create materialized view for performance metrics (can be refreshed periodically)
CREATE TABLE IF NOT EXISTS system_metrics (
    metric_id BIGSERIAL PRIMARY KEY,
    total_passengers_served BIGINT DEFAULT 0,
    total_rides_completed BIGINT DEFAULT 0,
    average_fare DOUBLE PRECISION DEFAULT 0.0,
    total_revenue DOUBLE PRECISION DEFAULT 0.0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_rides_status_created ON rides(status, created_at DESC);
CREATE INDEX idx_passengers_status_created ON passengers(status, created_at DESC);
