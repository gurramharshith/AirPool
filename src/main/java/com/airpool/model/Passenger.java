package com.airpool.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Represents a passenger requesting a ride.
 * Uses JPA for ORM mapping to PostgreSQL.
 */
@Entity
@Table(name = "passengers", indexes = {
    @Index(name = "idx_passenger_status", columnList = "status"),
    @Index(name = "idx_passenger_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Passenger {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String phoneNumber;
    
    @Column(nullable = false)
    private String name;
    
    @Column(nullable = false)
    private Integer luggageCount; // 0-3
    
    @Column(nullable = false)
    private Integer detourToleranceMinutes; // Max detour in minutes
    
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "latitude", column = @Column(name = "pickup_latitude")),
        @AttributeOverride(name = "longitude", column = @Column(name = "pickup_longitude"))
    })
    private Location pickupLocation;
    
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "latitude", column = @Column(name = "dropoff_latitude")),
        @AttributeOverride(name = "longitude", column = @Column(name = "dropoff_longitude"))
    })
    private Location dropoffLocation;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PassengerStatus status;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ride_id")
    @ToString.Exclude
    private Ride assignedRide;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;
    
    @Column
    private LocalDateTime cancelledAt;
    
    @Column(name = "base_fare")
    private Double baseFare;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        status = PassengerStatus.WAITING;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Validates passenger constraints.
     * Time Complexity: O(1)
     *
     * @return true if valid, false otherwise
     */
    public boolean isValid() {
        return luggageCount >= 0 && luggageCount <= 3
                && detourToleranceMinutes > 0
                && pickupLocation != null
                && dropoffLocation != null
                && pickupLocation.distanceKm(dropoffLocation) > 0.1; // Ensure different locations
    }

    /**
     * Get direct travel time without detours.
     * Time Complexity: O(1)
     */
    public int getDirectTravelTime() {
        return pickupLocation.estimateTravelTimeMinutes(dropoffLocation);
    }

    /**
     * Check if additional detour (in minutes) is within tolerance.
     * Time Complexity: O(1)
     */
    public boolean canTolerateTravelTime(int totalTravelTime) {
        int directTime = getDirectTravelTime();
        int detourTime = totalTravelTime - directTime;
        return detourTime <= detourToleranceMinutes;
    }
}
