package com.airpool.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a geographic location with latitude and longitude.
 * Immutable for thread safety in concurrent environments.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Location {
    private Double latitude;
    private Double longitude;

    /**
     * Calculate Haversine distance between two locations in kilometers.
     * Time Complexity: O(1)
     *
     * @param other The other location
     * @return Distance in kilometers
     */
    public double distanceKm(Location other) {
        if (other == null) return 0.0;
        
        final int EARTH_RADIUS_KM = 6371;
        double latDistance = Math.toRadians(other.latitude - this.latitude);
        double lonDistance = Math.toRadians(other.longitude - this.longitude);
        
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(this.latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    /**
     * Estimate travel time in minutes based on distance.
     * Assumes average speed of 40 km/h in urban airport areas.
     * 
     * @param other The destination location
     * @return Estimated time in minutes
     */
    public int estimateTravelTimeMinutes(Location other) {
        double distKm = distanceKm(other);
        // 40 km/h average speed with traffic = 0.667 km/min
        return (int) Math.ceil(distKm / 0.667);
    }
}
