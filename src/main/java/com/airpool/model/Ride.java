package com.airpool.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a shared ride/cab with multiple passengers.
 * Uses JPA for ORM mapping.
 */
@Entity
@Table(name = "rides", indexes = {
    @Index(name = "idx_ride_status", columnList = "status"),
    @Index(name = "idx_ride_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ride {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @OneToMany(mappedBy = "assignedRide", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    @ToString.Exclude
    private List<Passenger> passengers = new ArrayList<>();
    
    @Column(nullable = false)
    private Integer cabCapacity; // Max seats
    
    @Column(nullable = false)
    private Integer totalLuggageCapacity; // Max luggage units
    
    @Column
    private Integer currentLuggageCount;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RideStatus status;
    
    @Embedded
    @AttributeOverrides({
        @AttributeOverride(name = "latitude", column = @Column(name = "current_latitude")),
        @AttributeOverride(name = "longitude", column = @Column(name = "current_longitude"))
    })
    private Location currentLocation;
    
    @Column
    private Double totalRouteCostKm; // Total route distance
    
    @Column
    private Double totalFare;
    
    @Column
    private Integer estimatedDurationMinutes;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column
    private LocalDateTime updatedAt;
    
    @Column
    private LocalDateTime completedAt;
    
    @Column
    private LocalDateTime cancelledAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        status = RideStatus.WAITING;
        currentLuggageCount = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Check if ride has available seats.
     * Time Complexity: O(1)
     */
    public boolean hasAvailableSeats() {
        return passengers.size() < cabCapacity;
    }

    /**
     * Check if ride has luggage capacity.
     * Time Complexity: O(1)
     */
    public boolean hasLuggageCapacity(int requiredCapacity) {
        return (currentLuggageCount != null ? currentLuggageCount : 0) + requiredCapacity <= totalLuggageCapacity;
    }

    /**
     * Add passenger to ride.
     * Time Complexity: O(n) where n = passengers.size()
     */
    public boolean addPassenger(Passenger passenger) {
        if (!hasAvailableSeats()) return false;
        if (!hasLuggageCapacity(passenger.getLuggageCount())) return false;
        
        passengers.add(passenger);
        currentLuggageCount = (currentLuggageCount != null ? currentLuggageCount : 0) + passenger.getLuggageCount();
        return true;
    }

    /**
     * Remove passenger from ride.
     * Time Complexity: O(n) where n = passengers.size()
     */
    public void removePassenger(Passenger passenger) {
        if (passengers.remove(passenger)) {
            currentLuggageCount -= passenger.getLuggageCount();
        }
    }

    /**
     * Get all passengers in ride.
     * Time Complexity: O(1)
     */
    public int getPassengerCount() {
        return passengers.size();
    }

    /**
     * Get current occupancy rate.
     * Time Complexity: O(1)
     */
    public double getOccupancyRate() {
        return (double) passengers.size() / cabCapacity;
    }
}
