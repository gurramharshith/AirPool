package com.airpool.model;

public enum PassengerStatus {
    WAITING,           // Waiting for ride assignment
    CONFIRMED,         // Assigned to a ride
    PICKED_UP,         // Currently in vehicle
    DROPPED_OFF,       // Destination reached
    CANCELLED,         // Ride cancelled
    NO_MATCH           // Could not find suitable ride
}
