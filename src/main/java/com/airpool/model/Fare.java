package com.airpool.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Represents fare information for a ride.
 * Tracks pricing details and dynamic adjustments.
 */
@Entity
@Table(name = "fares", indexes = {
    @Index(name = "idx_fare_passenger_id", columnList = "passenger_id"),
    @Index(name = "idx_fare_ride_id", columnList = "ride_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Fare {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private Long passengerId;
    
    @Column(nullable = false)
    private Long rideId;
    
    @Column(nullable = false)
    private Double baseFare;
    
    @Column(nullable = false)
    private Double distanceChargeKm;
    
    @Column(nullable = false)
    private Double durationChargeMinute;
    
    @Column
    private Double surgePriceMultiplier; // 1.0 = no surge, 1.5 = 50% surge
    
    @Column
    private Double poolingDiscount; // Discount for shared ride
    
    @Column(nullable = false)
    private Double totalFare;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (surgePriceMultiplier == null) {
            surgePriceMultiplier = 1.0;
        }
        if (poolingDiscount == null) {
            poolingDiscount = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Calculate final fare after all adjustments.
     * Time Complexity: O(1)
     */
    public Double calculateFinal() {
        Double beforeSurge = baseFare + distanceChargeKm + durationChargeMinute;
        Double withSurge = beforeSurge * surgePriceMultiplier;
        return Math.max(0, withSurge - poolingDiscount);
    }
}
